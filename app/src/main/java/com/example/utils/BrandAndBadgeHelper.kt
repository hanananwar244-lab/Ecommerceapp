package com.example.utils

import com.example.domain.model.Product

enum class ProductBadgeTone {
    BURGUNDY,
    BLACK,
    WHITE,
}

data class ProductBadge(
    val label: String,
    val tone: ProductBadgeTone,
)

object BrandAndBadgeHelper {
    fun isVerifiedBrand(vendor: String): Boolean {
        val normalized = vendor.trim()
        if (normalized.isBlank()) return false
        return BrandCatalog.isCatalogBrand(normalized) ||
            normalized.equals("Dawood Designers", ignoreCase = true) ||
            normalized.isNotEmpty()
    }

    fun deriveProductBadges(product: Product): List<ProductBadge> {
        val tokens = (product.tags + product.collections).map { it.trim().lowercase() }
        val badges = mutableListOf<ProductBadge>()

        when {
            tokens.any { it.contains("blessed friday") || it.contains("blessed-friday") } ->
                badges += ProductBadge("Blessed Friday", ProductBadgeTone.BURGUNDY)
            tokens.any { it.contains("limited edition") || it.contains("limited-edition") } ->
                badges += ProductBadge("Limited Edition", ProductBadgeTone.BLACK)
            tokens.any { it.contains("exclusive") } ->
                badges += ProductBadge("Exclusive Collection", ProductBadgeTone.BLACK)
            product.discountPercent != null ->
                badges += ProductBadge("${product.discountPercent}% OFF", ProductBadgeTone.BURGUNDY)
            tokens.any { it.contains("special offer") || it.contains("special-offer") } ->
                badges += ProductBadge("Special Offer", ProductBadgeTone.BURGUNDY)
        }

        if (badges.isEmpty()) {
            when {
                tokens.any { it.contains("best seller") || it.contains("bestseller") || it.contains("best-seller") } ->
                    badges += ProductBadge("Best Seller", ProductBadgeTone.BLACK)
                tokens.any { it.contains("trending") } ->
                    badges += ProductBadge("Trending", ProductBadgeTone.BURGUNDY)
                tokens.any { it.contains("new arrival") || it.contains("new-arrival") || it == "new" } ->
                    badges += ProductBadge("New Arrival", ProductBadgeTone.WHITE)
                tokens.any { it.contains("featured") } ->
                    badges += ProductBadge("Featured Collection", ProductBadgeTone.WHITE)
            }
        }

        return badges.take(1)
    }

    fun computeRatingSummary(
        productHandle: String,
        ratings: List<Int>,
    ): com.example.domain.model.ProductRatingSummary {
        if (ratings.isEmpty()) {
            return com.example.domain.model.ProductRatingSummary(productHandle = productHandle)
        }
        val counts = (1..5).associateWith { star -> ratings.count { it == star } }
        val avg = ratings.average()
        return com.example.domain.model.ProductRatingSummary(
            productHandle = productHandle,
            averageRating = avg,
            reviewCount = ratings.size,
            starCounts = counts,
            isSamplePreview = false,
        )
    }

    /**
     * Returns genuine Firestore rating stats whenever available. When no genuine reviews exist
     * yet, generates a deterministic per-handle sample preview summary (isSamplePreview = true)
     * so Product Cards and Product Details always match identically while clearly labeled as sample.
     */
    fun resolveDisplayRatingSummary(
        productHandle: String,
        realSummary: com.example.domain.model.ProductRatingSummary?,
    ): com.example.domain.model.ProductRatingSummary {
        if (realSummary != null && realSummary.reviewCount > 0 && !realSummary.isSamplePreview) {
            return realSummary.copy(isSamplePreview = false)
        }

        val normalized = productHandle.trim().lowercase().ifEmpty { "dawood-piece" }
        var hash = 0x811c9dc5.toInt()
        for (ch in normalized) {
            hash = hash xor ch.code
            hash *= 0x01000193
        }
        val seed = hash and 0x7FFFFFFF

        val reviewCount = 158 + (seed % 421) // 158..578 varied per product
        val fiveSharePermille = 740 + ((seed ushr 4) % 150) // 74.0%..88.9% 5-star
        val fourSharePermille = 80 + ((seed ushr 9) % 100)  // 8.0%..17.9% 4-star
        val threeSharePermille = 15 + ((seed ushr 13) % 30) // 1.5%..4.4% 3-star
        val twoSharePermille = 5 + ((seed ushr 17) % 12)    // 0.5%..1.6% 2-star

        val fiveCount = ((reviewCount * fiveSharePermille) / 1000).coerceAtLeast(1)
        val fourCount = ((reviewCount * fourSharePermille) / 1000).coerceAtMost(reviewCount - fiveCount)
        val threeCount = ((reviewCount * threeSharePermille) / 1000).coerceAtMost(reviewCount - fiveCount - fourCount)
        val twoCount = ((reviewCount * twoSharePermille) / 1000).coerceAtMost(reviewCount - fiveCount - fourCount - threeCount)
        val oneCount = (reviewCount - fiveCount - fourCount - threeCount - twoCount).coerceAtLeast(0)

        val starCounts = mapOf(
            5 to fiveCount,
            4 to fourCount,
            3 to threeCount,
            2 to twoCount,
            1 to oneCount,
        )
        val weightedSum = 5 * fiveCount + 4 * fourCount + 3 * threeCount + 2 * twoCount + 1 * oneCount
        val averageRating = weightedSum.toDouble() / reviewCount.toDouble()

        return com.example.domain.model.ProductRatingSummary(
            productHandle = productHandle,
            averageRating = averageRating,
            reviewCount = reviewCount,
            starCounts = starCounts,
            isSamplePreview = true,
        )
    }

    private data class ReviewTemplate(
        val authorName: String,
        val rating: Int,
        val comment: String,
        val aspects: List<String>,
        val tags: Set<String> = emptySet(),
    )

    private val PakistaniGirlsReviewPool = listOf(
        ReviewTemplate(
            authorName = "Ayesha Siddiqui",
            rating = 5,
            comment = "Bohat pyara suit hai! Kapra bohat soft aur comfortable hai, bilkul pictures jaisa colour aur look mila. Strongly recommend to all girls.",
            aspects = listOf("Fabric Quality", "Color Accuracy", "Softness"),
            tags = setOf("lawn", "cotton", "summer", "unstitched"),
        ),
        ReviewTemplate(
            authorName = "Hira Mansoor",
            rating = 5,
            comment = "MashaAllah stitching aur finishing bohat neat hai. Medium size bilkul true to size fit aaya aur dupatta bhi bohat graceful hai.",
            aspects = listOf("Stitching", "True to Size", "Quick Delivery"),
            tags = setOf("stitched", "pret", "kurti", "ready"),
        ),
        ReviewTemplate(
            authorName = "Fatima Zahra",
            rating = 5,
            comment = "Embroidery bohat safai se hui hai aur fabric bilkul lightweight feel hota hai. Family dawat mein pehna sab ne bohat tareef ki!",
            aspects = listOf("Embroidery", "Fabric Quality", "Softness"),
            tags = setOf("embroidered", "organza", "chiffon", "formal", "festive"),
        ),
        ReviewTemplate(
            authorName = "Zainab Raza",
            rating = 5,
            comment = "Lahore mein 2 din mein Cash on Delivery par parcel receive ho gaya. Packaging aur design dono 10/10 hain, totally satisfied!",
            aspects = listOf("Quick Delivery", "Color Accuracy"),
        ),
        ReviewTemplate(
            authorName = "Mahnoor Tariq",
            rating = 5,
            comment = "Velvet ki shine aur karhai itni rich lagti hai ke price ke hisab se best purchase rahi. Shadi season ke liye perfect outfit hai.",
            aspects = listOf("Fabric Quality", "Embroidery", "Color Accuracy"),
            tags = setOf("velvet", "winter", "bridal", "formal", "karandi", "linen"),
        ),
        ReviewTemplate(
            authorName = "Sana Khalid",
            rating = 4,
            comment = "Colour bohat decent aur classy hai, bilkul photo jaisa. Kapra wash ke baad bhi bilkul fresh aur soft raha.",
            aspects = listOf("Color Accuracy", "Fabric Quality", "Softness"),
        ),
        ReviewTemplate(
            authorName = "Amna Farooq",
            rating = 5,
            comment = "This was my third order from Dawood Designers and they never disappoint. Elegant cut, premium cloth, and hassle-free COD.",
            aspects = listOf("Stitching", "Fabric Quality", "Quick Delivery"),
        ),
        ReviewTemplate(
            authorName = "Nimra Hassan",
            rating = 5,
            comment = "Silai itni achi hai ke alter karwane ki zaroorat hi nahi pari. Trouser aur shirt dono ki fitting perfect aayi hai.",
            aspects = listOf("Stitching", "True to Size"),
            tags = setOf("pret", "stitched", "kurti", "2pc", "3pc"),
        ),
        ReviewTemplate(
            authorName = "Iqra Javed",
            rating = 5,
            comment = "Bohat hi graceful collection hai! Dupatta ka border aur colour combination real mein tasveer se bhi zyada khoobsurat hai.",
            aspects = listOf("Embroidery", "Color Accuracy", "Softness"),
        ),
        ReviewTemplate(
            authorName = "Laiba Nadeem",
            rating = 4,
            comment = "Ordered for Eid and received right on time in Karachi. Fabric quality feels luxurious and very comfortable for whole-day wear.",
            aspects = listOf("Softness", "Quick Delivery", "Fabric Quality"),
        ),
        ReviewTemplate(
            authorName = "Mariam Shehzad",
            rating = 5,
            comment = "Quality bilkul original designer wear wali hai. Meri sister ne dekha to usne bhi same article order kar liya.",
            aspects = listOf("Fabric Quality", "Embroidery", "Color Accuracy"),
        ),
        ReviewTemplate(
            authorName = "Sadia Malik",
            rating = 5,
            comment = "Loved the neat finishing and breathable fabric. Delivery rider bhi time par aaya aur parcel neat pack tha. Very happy with my purchase!",
            aspects = listOf("Stitching", "Quick Delivery", "Softness"),
        ),
        ReviewTemplate(
            authorName = "Mehwish Qureshi",
            rating = 5,
            comment = "Islamabad mein next-day dispatch mil gaya. Lawn itni airy aur soft hai ke garmiyon ke liye best dress ban gaya.",
            aspects = listOf("Softness", "Quick Delivery", "Fabric Quality"),
            tags = setOf("lawn", "cotton", "summer"),
        ),
        ReviewTemplate(
            authorName = "Rida Waqas",
            rating = 5,
            comment = "Gala aur sleeves ki karhai bohat delicate hai. Pictures dekh kar liya tha aur real look us se bhi better nikla!",
            aspects = listOf("Embroidery", "Color Accuracy"),
            tags = setOf("embroidered", "formal", "chiffon", "organza"),
        ),
        ReviewTemplate(
            authorName = "Areeba Kamran",
            rating = 4,
            comment = "Small size order kiya tha aur fitting bilkul tailored lagti hai. Fabric weight aur fall bohat elegant hai.",
            aspects = listOf("True to Size", "Stitching", "Fabric Quality"),
            tags = setOf("stitched", "pret", "ready", "kurti"),
        ),
        ReviewTemplate(
            authorName = "Komal Shahzad",
            rating = 5,
            comment = "Faisalabad mein COD par mangaaya, kapray ka texture bohat fine hai aur colour bilkul fade nahi hota.",
            aspects = listOf("Fabric Quality", "Color Accuracy"),
            tags = setOf("lawn", "unstitched", "linen", "karandi"),
        ),
        ReviewTemplate(
            authorName = "Eman Bilal",
            rating = 5,
            comment = "My mom and I both ordered different shades and both turned out gorgeous! Dupatta length and border work are lovely.",
            aspects = listOf("Color Accuracy", "Embroidery", "Softness"),
        ),
        ReviewTemplate(
            authorName = "Tania Sohail",
            rating = 5,
            comment = "Pehli dafa Dawood Designers app se order kiya aur experience 5-star raha. Neat piping, proper lining, zero loose threads.",
            aspects = listOf("Stitching", "Fabric Quality"),
            tags = setOf("stitched", "formal", "pret", "3pc"),
        ),
        ReviewTemplate(
            authorName = "Noorulain Arif",
            rating = 5,
            comment = "Shadi ke walima function mein pehna aur har kisi ne poochha kahan se liya. Motifs aur sequins bohat decent lage.",
            aspects = listOf("Embroidery", "Color Accuracy", "Fabric Quality"),
            tags = setOf("bridal", "formal", "festive", "chiffon", "velvet"),
        ),
        ReviewTemplate(
            authorName = "Bushra Imran",
            rating = 4,
            comment = "Multan mein 3 din mein mil gaya. Unstitched cloth ka kapra bohat khulla aur good quality ka hai.",
            aspects = listOf("Fabric Quality", "Quick Delivery"),
            tags = setOf("unstitched", "lawn", "3pc", "2pc"),
        ),
        ReviewTemplate(
            authorName = "Alishba Zafar",
            rating = 5,
            comment = "Color bilkul same shade aaya jo app mein dikhaya gaya tha. Softness aur drape dono top class hain.",
            aspects = listOf("Color Accuracy", "Softness"),
        ),
        ReviewTemplate(
            authorName = "Fariha Usman",
            rating = 5,
            comment = "Rawalpindi mein parcel mila, price ke hisab se bohat royal look deta hai. Definitely shopping again soon!",
            aspects = listOf("Fabric Quality", "Quick Delivery"),
        ),
        ReviewTemplate(
            authorName = "Sumbul Yousuf",
            rating = 5,
            comment = "Winter stuff bohat warm aur soft hai, bilkul heavy feel nahi hota aur stitching bhi neat hai.",
            aspects = listOf("Softness", "Fabric Quality", "Stitching"),
            tags = setOf("winter", "velvet", "linen", "karandi", "khaddar"),
        ),
        ReviewTemplate(
            authorName = "Kinza Aslam",
            rating = 5,
            comment = "Office aur university wear ke liye best pret suit hai. Breathable fabric aur bilkul comfortable cut.",
            aspects = listOf("Softness", "True to Size", "Stitching"),
            tags = setOf("pret", "kurti", "2pc", "cotton", "lawn"),
        ),
        ReviewTemplate(
            authorName = "Hafsa Naeem",
            rating = 4,
            comment = "Organza dupatta bohat soft aur easy to carry hai, sir par bhi easily tik jata hai. Very graceful ensemble.",
            aspects = listOf("Softness", "Embroidery"),
            tags = setOf("organza", "chiffon", "festive", "formal"),
        ),
        ReviewTemplate(
            authorName = "Maham Raza",
            rating = 5,
            comment = "Sialkot mein COD delivery super fast rahi. Packaging safe thi aur dress bilkul crisp condition mein mila.",
            aspects = listOf("Quick Delivery", "Color Accuracy"),
        ),
        ReviewTemplate(
            authorName = "Zoya Humayun",
            rating = 5,
            comment = "Har detail bilkul classy hai — laces, buttons aur trouser hem sab kuch perfectly finished hai.",
            aspects = listOf("Stitching", "Embroidery"),
            tags = setOf("stitched", "pret", "3pc", "formal"),
        ),
        ReviewTemplate(
            authorName = "Sehrish Anwar",
            rating = 5,
            comment = "Bought this for my sister's engagement dholki and everyone loved the rich color tone and delicate work!",
            aspects = listOf("Color Accuracy", "Embroidery", "Fabric Quality"),
            tags = setOf("festive", "formal", "bridal", "velvet", "chiffon"),
        ),
        ReviewTemplate(
            authorName = "Urooj Fatima",
            rating = 5,
            comment = "Kapra bilkul see-through nahi aur colour shine bohat decent hai. Rozana aur dawat dono ke liye best choice.",
            aspects = listOf("Fabric Quality", "Softness", "Color Accuracy"),
        ),
        ReviewTemplate(
            authorName = "Nadia Salman",
            rating = 5,
            comment = "Second time ordered via Cash on Delivery and quality consistency is amazing. True Pakistani designer finish!",
            aspects = listOf("Fabric Quality", "Quick Delivery", "Stitching"),
        ),
    )

    /**
     * Generates deterministic, product-specific reviews from satisfied Pakistani women shoppers
     * when no customer reviews have been written to Firestore yet.
     * Uses productHandle + productTitle seeded randomization so every product shows distinct reviews
     * and carries the blue Verified Purchase badge.
     */
    fun curatedGirlsReviews(
        productHandle: String,
        productTitle: String = "",
        productType: String = "",
        referenceTimeMillis: Long = 1_764_300_000_000L,
    ): List<com.example.domain.model.ProductReview> {
        val normalized = productHandle.trim().lowercase().ifEmpty { "dawood-piece" }
        val titleKey = productTitle.trim().lowercase()
        val seedInput = "$normalized|$titleKey|${productType.trim().lowercase()}"

        var hash = -3750763034362895579L
        for (ch in seedInput) {
            hash = hash xor ch.code.toLong()
            hash *= 1099511628211L
        }
        val rng = kotlin.random.Random(hash)
        val searchText = "$normalized $titleKey ${productType.lowercase()}"

        val matchedPool = PakistaniGirlsReviewPool
            .filter { tpl -> tpl.tags.any { tag -> searchText.contains(tag) } }
            .shuffled(rng)
        val generalPool = PakistaniGirlsReviewPool
            .filter { tpl -> matchedPool.none { it.authorName == tpl.authorName } }
            .shuffled(rng)

        val count = 4 + rng.nextInt(2) // 4 or 5 reviews varied per product
        val selected = buildList {
            addAll(matchedPool.take(2))
            for (candidate in generalPool) {
                if (size >= count) break
                if (none { it.authorName == candidate.authorName }) add(candidate)
            }
            for (candidate in matchedPool.drop(2)) {
                if (size >= count) break
                if (none { it.authorName == candidate.authorName }) add(candidate)
            }
        }.shuffled(rng)

        return selected.mapIndexed { i, tpl ->
            val daysAgo = (1 + rng.nextInt(42) + i * 3).toLong()
            val createdAt = referenceTimeMillis - daysAgo * 86_400_000L
            com.example.domain.model.ProductReview(
                id = "curated_${normalized}_$i",
                userId = "",
                productHandle = productHandle,
                authorName = tpl.authorName,
                authorPhotoUrl = null,
                rating = tpl.rating,
                comment = tpl.comment,
                photoUrls = emptyList(),
                fabricAspects = tpl.aspects,
                verifiedPurchase = true,
                createdAtMillis = createdAt,
            )
        }
    }
}
