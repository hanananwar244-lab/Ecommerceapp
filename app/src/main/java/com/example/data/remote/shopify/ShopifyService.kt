package com.example.data.remote.shopify

import com.example.domain.model.CategoryMenuNode
import com.example.domain.model.CategorySubItem
import com.example.domain.model.Money
import com.example.domain.model.Product
import com.example.domain.model.ProductImage
import com.example.domain.model.ProductOption
import com.example.domain.model.ProductVariant
import com.example.domain.model.PromotionalBanner
import com.example.domain.model.SelectedOption
import com.example.domain.model.StoreCollection
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

interface ShopifyStorefrontRetrofitApi {
    @POST("api/{version}/graphql.json")
    suspend fun executeGraphQL(
        @Path("version") version: String,
        @Header("X-Shopify-Storefront-Access-Token") storefrontToken: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>
}

class ShopifyConfigMissingException(
    message: String = "Storefront API credentials are not configured yet.",
) : IllegalStateException(message)

class ShopifyApiException(
    message: String,
) : RuntimeException(message)

class ShopifyService(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    },
) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val websiteClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val api: ShopifyStorefrontRetrofitApi = Retrofit.Builder()
        .baseUrl("${ShopifyConfig.STORE_URL}/")
        .client(okHttpClient)
        .build()
        .create(ShopifyStorefrontRetrofitApi::class.java)

    suspend fun <T> execute(
        query: String,
        variables: Map<String, JsonElement> = emptyMap(),
        dataSerializer: KSerializer<T>,
    ): T = withContext(Dispatchers.IO) {
        if (!ShopifyConfig.isConfigured) {
            throw ShopifyConfigMissingException()
        }

        val payload = GraphQLRequestPayload(query = query, variables = variables)
        val payloadJson = json.encodeToString(GraphQLRequestPayload.serializer(), payload)
        val requestBody = payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType())

        val response = api.executeGraphQL(
            version = ShopifyConfig.API_VERSION,
            storefrontToken = ShopifyConfig.storefrontToken,
            body = requestBody,
        )

        val rawBody = response.body()?.string() ?: response.errorBody()?.string().orEmpty()
        if (!response.isSuccessful) {
            throw ShopifyApiException("Storefront HTTP ${response.code()}: ${rawBody.take(220)}")
        }

        val wrapperSerializer = GraphQLResponse.serializer(dataSerializer)
        val parsed = json.decodeFromString(wrapperSerializer, rawBody)

        if (!parsed.errors.isNullOrEmpty() && parsed.data == null) {
            throw ShopifyApiException(parsed.errors.joinToString("; ") { it.message })
        }

        parsed.data ?: throw ShopifyApiException("Empty response received from Dawood Designers storefront.")
    }

    /**
     * Retrieves actual promotional slider/banner image URLs from dawooddesigners.com
     * when custom Shopify `app_banner` metaobjects are not configured in the store.
     */
    suspend fun fetchStorefrontHomepageBanners(
        collections: List<StoreCollection>,
    ): List<PromotionalBanner> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${ShopifyConfig.STORE_URL}/")
            .header("User-Agent", "DawoodDesignersAndroid/1.0")
            .get()
            .build()

        val html = runCatching {
            websiteClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                resp.body?.string().orEmpty()
            }
        }.getOrDefault("")

        if (html.isBlank()) return@withContext emptyList()

        // Match Shopify slideshow / banner blocks and cdn/shop/files images from the official storefront
        val slideRegex = Regex(
            """<(?:div|section|a)[^>]*class="[^"]*(?:slideshow|banner|hero|swiper-slide|slide-item)[^"]*"[^>]*>[\s\S]{0,1800}?<img[^>]+(?:src|data-src)="([^"]+)"[^>]*>""",
            RegexOption.IGNORE_CASE,
        )
        val cdnImgRegex = Regex(
            """(?:https?:)?//dawooddesigners\.com/cdn/shop/files/[^"'\s>]+?\.(?:jpg|jpeg|png|webp)(?:\?[^"'\s>]*)?""",
            RegexOption.IGNORE_CASE,
        )
        val collectionHrefRegex = Regex("""href="/collections/([a-zA-Z0-9_-]+)"""", RegexOption.IGNORE_CASE)
        val productHrefRegex = Regex("""href="/products/([a-zA-Z0-9_-]+)"""", RegexOption.IGNORE_CASE)
        val altRegex = Regex("""alt="([^"]*)"""", RegexOption.IGNORE_CASE)

        val candidates = mutableListOf<PromotionalBanner>()
        val seenUrls = mutableSetOf<String>()

        slideRegex.findAll(html).take(8).forEachIndexed { index, match ->
            val block = match.value
            val rawUrl = match.groupValues.getOrNull(1).orEmpty()
            val normalized = normalizeCdnUrl(rawUrl)
            if (normalized != null && isBannerCandidateUrl(normalized) && seenUrls.add(normalized)) {
                val colHandle = collectionHrefRegex.find(block)?.groupValues?.getOrNull(1)
                val prodHandle = productHrefRegex.find(block)?.groupValues?.getOrNull(1)
                val altTitle = altRegex.find(block)?.groupValues?.getOrNull(1)?.trim()
                val matchedCol = collections.firstOrNull { it.handle.equals(colHandle, ignoreCase = true) }
                candidates += PromotionalBanner(
                    id = "web_banner_$index",
                    title = altTitle?.takeIf { it.length in 3..64 }
                        ?: matchedCol?.title
                        ?: "Dawood Designers",
                    subtitle = matchedCol?.description?.take(90) ?: "",
                    ctaLabel = matchedCol?.let { "Shop ${it.title}" } ?: "Shop Collection",
                    targetCollectionHandle = colHandle ?: matchedCol?.handle,
                    targetProductHandle = prodHandle,
                    imageUrl = normalized,
                )
            }
        }

        if (candidates.isEmpty()) {
            cdnImgRegex.findAll(html)
                .mapNotNull { normalizeCdnUrl(it.value) }
                .filter { isBannerCandidateUrl(it) && seenUrls.add(it) }
                .take(4)
                .forEachIndexed { idx, url ->
                    val fallbackCol = collections.getOrNull(idx)
                    candidates += PromotionalBanner(
                        id = "cdn_banner_$idx",
                        title = fallbackCol?.title ?: "Dawood Designers Collection",
                        subtitle = fallbackCol?.description?.take(90) ?: "",
                        ctaLabel = "Explore",
                        targetCollectionHandle = fallbackCol?.handle,
                        imageUrl = url,
                    )
                }
        }

        candidates.take(5)
    }

    private fun normalizeCdnUrl(raw: String): String? {
        val cleaned = raw.trim().replace("&amp;", "&")
        if (cleaned.isBlank()) return null
        val full = when {
            cleaned.startsWith("https://") -> cleaned
            cleaned.startsWith("http://") -> cleaned.replaceFirst("http://", "https://")
            cleaned.startsWith("//") -> "https:$cleaned"
            cleaned.startsWith("/") -> "${ShopifyConfig.STORE_URL}$cleaned"
            else -> return null
        }
        // Resize Shopify CDN URL to <=960px wide to conserve RAM on 2GB devices
        return full.replace(Regex("""\{width\}""", RegexOption.IGNORE_CASE), "960")
    }

    private fun isBannerCandidateUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (lower.endsWith(".svg") || lower.contains(".svg?")) return false
        val excluded = listOf("logo", "icon", "favicon", "badge", "payment", "whatsapp", "avatar", "spinner")
        return excluded.none { lower.contains(it) } && lower.contains("/cdn/shop/")
    }

    /**
     * Public Shopify read-only JSON fallback used automatically when SHOPIFY_STOREFRONT_TOKEN
     * is not configured yet, so Dawood Designers shows live store collections & products immediately.
     */
    suspend fun fetchPublicCollections(limit: Int = 50): List<StoreCollection> = withContext(Dispatchers.IO) {
        val body = fetchRawGet("${ShopifyConfig.STORE_URL}/collections.json?limit=$limit")
        val parsed = json.decodeFromString(PublicCollectionsWrapperDto.serializer(), body)
        parsed.collections.map { dto ->
            StoreCollection(
                id = "gid://shopify/Collection/${dto.id}",
                handle = dto.handle,
                title = dto.title,
                description = dto.description.orEmpty().replace(Regex("<[^>]*>"), " ").trim(),
                imageUrl = dto.image?.src,
                productCount = dto.productsCount,
            )
        }
    }

    suspend fun fetchPublicProducts(limit: Int = 40, page: Int = 1): List<Product> = withContext(Dispatchers.IO) {
        val body = fetchRawGet("${ShopifyConfig.STORE_URL}/products.json?limit=$limit&page=$page")
        val parsed = json.decodeFromString(PublicProductsWrapperDto.serializer(), body)
        parsed.products.map { it.toDomainProduct() }
    }

    suspend fun fetchAllPublicProductsCatalog(maxPages: Int = 6): List<Product> = withContext(Dispatchers.IO) {
        val pageSize = 250
        val collected = mutableListOf<Product>()
        val seenIds = mutableSetOf<String>()
        for (page in 1..maxPages) {
            val batch = runCatching { fetchPublicProducts(limit = pageSize, page = page) }
                .getOrDefault(emptyList())
            if (batch.isEmpty()) break
            batch.forEach { product ->
                if (seenIds.add(product.id)) {
                    collected += product
                }
            }
            if (batch.size < pageSize) break
        }
        collected
    }

    suspend fun fetchPublicCollectionProducts(handle: String, limit: Int = 50): List<Product> = withContext(Dispatchers.IO) {
        val body = fetchRawGet("${ShopifyConfig.STORE_URL}/collections/$handle/products.json?limit=$limit")
        val parsed = json.decodeFromString(PublicProductsWrapperDto.serializer(), body)
        parsed.products.map { it.toDomainProduct(listOf(handle)) }
    }

    suspend fun fetchPublicBestSellingProductImagesByCollection(
        handles: List<String>,
        maxCollections: Int = 18,
    ): Map<String, String> = withContext(Dispatchers.IO) {
        val targetHandles = handles.filter { it.isNotBlank() }.distinct().take(maxCollections)
        if (targetHandles.isEmpty()) return@withContext emptyMap()
        coroutineScope {
            targetHandles.map { handle ->
                async {
                    val imgUrl = runCatching {
                        val body = fetchRawGet(
                            "${ShopifyConfig.STORE_URL}/collections/$handle/products.json?sort_by=best-selling&limit=1"
                        )
                        val parsed = json.decodeFromString(PublicProductsWrapperDto.serializer(), body)
                        parsed.products.firstOrNull()?.images?.firstOrNull()?.src
                            ?: parsed.products.firstOrNull()?.variants?.firstOrNull()?.featuredImage?.src
                    }.getOrNull()
                    if (!imgUrl.isNullOrBlank()) handle.lowercase() to imgUrl else null
                }
            }.awaitAll().filterNotNull().toMap()
        }
    }

    suspend fun fetchPublicProductByHandle(handle: String): Product? = withContext(Dispatchers.IO) {
        val body = fetchRawGet("${ShopifyConfig.STORE_URL}/products/$handle.json")
        val parsed = json.decodeFromString(PublicSingleProductWrapperDto.serializer(), body)
        parsed.product?.toDomainProduct()
    }

    /**
     * Dynamically extracts parent categories and nested subcategory links directly from
     * dawooddesigners.com's live storefront navigation (<nav> / header menus).
     */
    suspend fun fetchStorefrontNavigationMenu(
        collections: List<StoreCollection>,
    ): List<CategoryMenuNode> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${ShopifyConfig.STORE_URL}/")
            .header("User-Agent", "DawoodDesignersAndroid/1.0")
            .get()
            .build()

        val html = runCatching {
            websiteClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                resp.body?.string().orEmpty()
            }
        }.getOrDefault("")

        if (html.isBlank()) return@withContext emptyList()

        val navBlock = Regex("""<nav[^>]*>([\s\S]{100,45000}?)</nav>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.value }
            .maxByOrNull { block ->
                Regex("""href="/collections/""", RegexOption.IGNORE_CASE).findAll(block).count()
            }
            ?: html.take(65000)

        val anchorRegex = Regex(
            """<a[^>]+href="([^"]*)"[^>]*>([\s\S]{1,180}?)</a>""",
            RegexOption.IGNORE_CASE,
        )
        val liSplitRegex = Regex("""<li\b[^>]*>""", RegexOption.IGNORE_CASE)
        val nestedListRegex = Regex("""<(?:ul|div)[^>]*class="[^"]*(?:sub|drop|child|mega)[^"]*"[^>]*>([\s\S]{0,12000}?)<(?:/)?(?:ul|div)>""", RegexOption.IGNORE_CASE)

        val collectionByHandle = collections.associateBy { it.handle.lowercase() }
        val nodes = mutableListOf<CategoryMenuNode>()
        val seenNodeKeys = mutableSetOf<String>()

        // Parse top-level navigation list segments
        val topChunks = navBlock.split(liSplitRegex).drop(1).take(40)
        for ((idx, chunk) in topChunks.withIndex()) {
            val topAnchorMatch = anchorRegex.find(chunk) ?: continue
            val href = topAnchorMatch.groupValues[1].trim()
            val rawTitle = cleanHtmlLabel(topAnchorMatch.groupValues[2])
            if (rawTitle.length !in 2..48) continue
            if (isNonCategoryNavLabel(rawTitle, href)) continue

            val parentHandle = extractCollectionHandle(href)
            val matchedParentCol = parentHandle?.let { collectionByHandle[it.lowercase()] }
                ?: collections.firstOrNull { it.title.equals(rawTitle, ignoreCase = true) }

            val subAnchorArea = nestedListRegex.find(chunk)?.value
                ?: chunk.substringAfter(topAnchorMatch.value).substringBefore("</li>")

            val subs = mutableListOf<CategorySubItem>()
            val seenSubKeys = mutableSetOf<String>()
            anchorRegex.findAll(subAnchorArea).forEachIndexed { subIdx, subMatch ->
                val subHref = subMatch.groupValues[1].trim()
                val subTitle = cleanHtmlLabel(subMatch.groupValues[2])
                if (subTitle.length !in 2..52) return@forEachIndexed
                if (subTitle.equals(rawTitle, ignoreCase = true)) return@forEachIndexed
                if (isNonCategoryNavLabel(subTitle, subHref)) return@forEachIndexed

                val subHandle = extractCollectionHandle(subHref)
                val queryParam = extractSearchQuery(subHref)
                val targetHandle = subHandle ?: matchedParentCol?.handle.orEmpty()
                if (targetHandle.isBlank() && queryParam.isBlank()) return@forEachIndexed

                val subCol = subHandle?.let { collectionByHandle[it.lowercase()] }
                val key = "${targetHandle.lowercase()}|${subTitle.lowercase()}"
                if (seenSubKeys.add(key)) {
                    subs += CategorySubItem(
                        id = "sub_${idx}_$subIdx",
                        title = subTitle,
                        collectionHandle = targetHandle,
                        queryFilter = if (subHandle == null) queryParam.ifBlank { subTitle } else "",
                        imageUrl = subCol?.imageUrl,
                    )
                }
            }

            if (matchedParentCol == null && parentHandle == null && subs.isEmpty()) continue

            val nodeKey = (matchedParentCol?.handle ?: parentHandle ?: rawTitle).lowercase()
            if (seenNodeKeys.add(nodeKey)) {
                nodes += CategoryMenuNode(
                    id = "nav_${idx}_$nodeKey",
                    title = rawTitle,
                    collectionHandle = matchedParentCol?.handle ?: parentHandle.orEmpty(),
                    imageUrl = matchedParentCol?.imageUrl ?: subs.firstNotNullOfOrNull { it.imageUrl },
                    productCount = matchedParentCol?.productCount,
                    subcategories = subs,
                )
            }
        }

        nodes
    }

    private fun extractCollectionHandle(href: String): String? {
        val cleaned = href.substringBefore("?").substringBefore("#").trimEnd('/')
        val match = Regex("""/collections/([a-zA-Z0-9_-]+)$""", RegexOption.IGNORE_CASE).find(cleaned)
        val handle = match?.groupValues?.getOrNull(1)
        return handle?.takeUnless { it.equals("all", ignoreCase = true) }
    }

    private fun extractSearchQuery(href: String): String {
        val qMatch = Regex("""[?&]q=([^&#]+)""").find(href) ?: return ""
        return runCatching {
            java.net.URLDecoder.decode(qMatch.groupValues[1], "UTF-8")
        }.getOrDefault("").trim()
    }

    private fun cleanHtmlLabel(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isNonCategoryNavLabel(label: String, href: String): Boolean {
        val lowerLabel = label.lowercase()
        val lowerHref = href.lowercase()
        val ignoredLabels = setOf(
            "home", "search", "cart", "bag", "login", "account", "register",
            "sign in", "wishlist", "track order", "contact", "contact us",
            "about", "about us", "privacy policy", "terms", "faq",
        )
        if (lowerLabel in ignoredLabels) return true
        return lowerHref.startsWith("mailto:") || lowerHref.startsWith("tel:") || lowerHref == "#"
    }

    private fun fetchRawGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DawoodDesignersAndroid/1.0")
            .header("Accept", "application/json")
            .get()
            .build()
        websiteClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw ShopifyApiException("Storefront HTTP ${resp.code}: ${raw.take(180)}")
            }
            return raw
        }
    }

    private fun PublicProductDto.toDomainProduct(collectionHandles: List<String> = emptyList()): Product {
        val domainImages = images.mapIndexed { idx, img ->
            ProductImage(
                id = img.id?.toString() ?: "img_$idx",
                url = img.src,
                altText = img.alt,
            )
        }
        val domainOptions = options.mapIndexed { idx, opt ->
            ProductOption(
                id = opt.id?.toString() ?: "opt_$idx",
                name = opt.name,
                values = opt.values,
            )
        }
        val domainVariants = variants.map { v ->
            val vPrice = v.price.toDoubleOrNull() ?: 0.0
            val vCompare = v.compareAtPrice?.toDoubleOrNull()?.takeIf { it > vPrice }
            val selected = buildList {
                listOf(v.option1, v.option2, v.option3).forEachIndexed { idx, value ->
                    val optionName = domainOptions.getOrNull(idx)?.name ?: "Option ${idx + 1}"
                    if (!value.isNullOrBlank()) {
                        add(SelectedOption(name = optionName, value = value))
                    }
                }
            }
            ProductVariant(
                id = "gid://shopify/ProductVariant/${v.id}",
                title = v.title.ifBlank { "Default Title" },
                sku = v.sku,
                price = Money(amount = vPrice, currencyCode = "PKR"),
                compareAtPrice = vCompare?.let { Money(amount = it, currencyCode = "PKR") },
                availableForSale = v.available ?: true,
                quantityAvailable = null,
                selectedOptions = selected,
                imageUrl = v.featuredImage?.src ?: domainImages.firstOrNull()?.url,
            )
        }

        val minVariantPrice = domainVariants.minOfOrNull { it.price.amount } ?: 0.0
        val maxComparePrice = domainVariants.mapNotNull { it.compareAtPrice?.amount }.maxOrNull()
        val parsedTags = when (val t = tags) {
            is JsonArray -> t.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }.filter { it.isNotBlank() }
            is JsonPrimitive -> t.contentOrNull.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        val plainDesc = bodyHtml.orEmpty()
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        return Product(
            id = "gid://shopify/Product/$id",
            handle = handle,
            title = title,
            description = plainDesc,
            descriptionHtml = bodyHtml.orEmpty(),
            vendor = vendor.ifBlank { "Dawood Designers" },
            productType = productType,
            tags = parsedTags,
            availableForSale = domainVariants.any { it.availableForSale },
            price = Money(amount = minVariantPrice, currencyCode = "PKR"),
            compareAtPrice = maxComparePrice?.takeIf { it > minVariantPrice }?.let { Money(it, "PKR") },
            images = domainImages,
            options = domainOptions,
            variants = domainVariants,
            collections = collectionHandles,
        )
    }
}

@Serializable
private data class PublicCollectionsWrapperDto(
    val collections: List<PublicCollectionDto> = emptyList(),
)

@Serializable
private data class PublicCollectionDto(
    val id: Long = 0L,
    val handle: String = "",
    val title: String = "",
    val description: String? = null,
    @SerialName("products_count") val productsCount: Int? = null,
    val image: PublicImageDto? = null,
)

@Serializable
private data class PublicProductsWrapperDto(
    val products: List<PublicProductDto> = emptyList(),
)

@Serializable
private data class PublicSingleProductWrapperDto(
    val product: PublicProductDto? = null,
)

@Serializable
private data class PublicProductDto(
    val id: Long = 0L,
    val title: String = "",
    val handle: String = "",
    @SerialName("body_html") val bodyHtml: String? = null,
    val vendor: String = "Dawood Designers",
    @SerialName("product_type") val productType: String = "",
    val tags: JsonElement? = null,
    val variants: List<PublicVariantDto> = emptyList(),
    val images: List<PublicImageDto> = emptyList(),
    val options: List<PublicOptionDto> = emptyList(),
)

@Serializable
private data class PublicVariantDto(
    val id: Long = 0L,
    val title: String = "",
    val option1: String? = null,
    val option2: String? = null,
    val option3: String? = null,
    val sku: String? = null,
    val available: Boolean? = null,
    val price: String = "0",
    @SerialName("compare_at_price") val compareAtPrice: String? = null,
    @SerialName("featured_image") val featuredImage: PublicImageDto? = null,
)

@Serializable
private data class PublicImageDto(
    val id: Long? = null,
    val src: String = "",
    val alt: String? = null,
)

@Serializable
private data class PublicOptionDto(
    val id: Long? = null,
    val name: String = "",
    val values: List<String> = emptyList(),
)
