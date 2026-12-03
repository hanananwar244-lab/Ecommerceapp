package com.example.data.repository

import com.example.data.local.LocalPreferencesStore
import com.example.data.remote.shopify.CollectionByHandleDataDto
import com.example.data.remote.shopify.CollectionsDataDto
import com.example.data.remote.shopify.ProductByHandleDataDto
import com.example.data.remote.shopify.ProductsDataDto
import com.example.data.remote.shopify.ShopAndBannersDataDto
import com.example.data.remote.shopify.ShopifyGraphQLQueries
import com.example.data.remote.shopify.ShopifyMappers.toBanners
import com.example.data.remote.shopify.ShopifyMappers.toDomain
import com.example.data.remote.shopify.ShopifyService
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductSortOrder
import com.example.domain.repository.HomeShowcaseData
import com.example.domain.repository.ProductRepository
import com.example.utils.BrandCatalog
import com.example.utils.CollectionImageEnricher
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonPrimitive

class ShopifyProductRepository(
    private val shopifyService: ShopifyService,
    private val localStore: LocalPreferencesStore,
) : ProductRepository {

    private var cachedShowcase: HomeShowcaseData? = null
    private var cachedFullPublicCatalog: List<Product>? = null
    private val productCache = mutableMapOf<String, Product>()

    fun findCachedProductByVariantId(variantId: String): Product? {
        return productCache.values.firstOrNull { product ->
            product.variants.any { it.id == variantId }
        }
    }

    override suspend fun getCachedHomeShowcase(): HomeShowcaseData? {
        cachedShowcase?.let { return it }
        return localStore.getCachedHomeShowcase()?.also { loaded ->
            cachedShowcase = loaded
            (loaded.newArrivals + loaded.bestSellers + loaded.featuredProducts + loaded.saleProducts)
                .forEach { productCache[it.handle] = it }
        }
    }

    override suspend fun getHomeShowcase(forceRefresh: Boolean): Result<HomeShowcaseData> {
        if (!forceRefresh) {
            getCachedHomeShowcase()?.let { return Result.success(it) }
        }
        return try {
            if (!ShopifyConfig.isConfigured) {
                val rawCollections = runCatching { shopifyService.fetchPublicCollections(50) }
                    .getOrDefault(emptyList())
                val products = shopifyService.fetchPublicProducts(40)
                products.forEach { productCache[it.handle] = it }

                val bestSellingByCollection = runCatching {
                    shopifyService.fetchPublicBestSellingProductImagesByCollection(
                        handles = rawCollections.map { it.handle },
                        maxCollections = 18,
                    )
                }.getOrDefault(emptyMap())
                val bestSellersList = products.drop(2).take(10).ifEmpty { products.take(10) }
                val enrichedCollections = CollectionImageEnricher.enrichWithPopularProductImages(
                    collections = rawCollections,
                    bestSellingImageByHandle = bestSellingByCollection,
                    bestSellers = bestSellersList,
                    allProducts = products,
                )
                val navNodes = runCatching {
                    shopifyService.fetchStorefrontNavigationMenu(enrichedCollections)
                }.getOrDefault(emptyList())
                val collections = CollectionImageEnricher.orderByShopMenu(
                    collections = enrichedCollections,
                    menuHandles = navNodes.map { it.collectionHandle },
                    menuTitles = navNodes.map { it.title },
                )

                val saleProducts = products.filter { it.hasDiscount }.take(10)
                val featuredProducts = products
                    .filter { p -> p.tags.any { it.contains("featured", ignoreCase = true) || it.contains("luxury", ignoreCase = true) } }
                    .ifEmpty { products.take(8) }
                val trendingProducts = products
                    .filter { p -> p.tags.any { it.contains("trending", ignoreCase = true) } }
                    .ifEmpty { products.drop(4).take(8).ifEmpty { products.take(8) } }

                val websiteBanners = runCatching {
                    shopifyService.fetchStorefrontHomepageBanners(collections)
                }.getOrDefault(emptyList())
                val banners = if (websiteBanners.isNotEmpty()) {
                    websiteBanners
                } else {
                    ShopAndBannersDataDto().toBanners(collections)
                }

                val showcase = HomeShowcaseData(
                    banners = banners,
                    collections = collections,
                    newArrivals = products.take(10),
                    bestSellers = bestSellersList,
                    trendingProducts = trendingProducts,
                    featuredProducts = featuredProducts,
                    saleProducts = saleProducts,
                )
                cachedShowcase = showcase
                runCatching { localStore.saveCachedHomeShowcase(showcase) }
                return Result.success(showcase)
            }

            val collectionsResp = shopifyService.execute(
                query = ShopifyGraphQLQueries.COLLECTIONS_QUERY,
                variables = mapOf("first" to JsonPrimitive(50)),
                dataSerializer = CollectionsDataDto.serializer(),
            )
            val rawGraphCollections = collectionsResp.collections?.edges?.map { it.node.toDomain() }.orEmpty()

            val shopMetaResp = runCatching {
                shopifyService.execute(
                    query = ShopifyGraphQLQueries.SHOP_AND_BANNERS,
                    dataSerializer = ShopAndBannersDataDto.serializer(),
                )
            }.getOrNull()

            val newestResp = shopifyService.execute(
                query = ShopifyGraphQLQueries.PRODUCTS_QUERY,
                variables = mapOf(
                    "first" to JsonPrimitive(14),
                    "sortKey" to JsonPrimitive("CREATED_AT"),
                    "reverse" to JsonPrimitive(true),
                ),
                dataSerializer = ProductsDataDto.serializer(),
            )
            val newestProducts = newestResp.products?.edges?.map { it.node.toDomain() }.orEmpty()

            val bestSellingResp = shopifyService.execute(
                query = ShopifyGraphQLQueries.PRODUCTS_QUERY,
                variables = mapOf(
                    "first" to JsonPrimitive(12),
                    "sortKey" to JsonPrimitive("BEST_SELLING"),
                    "reverse" to JsonPrimitive(false),
                ),
                dataSerializer = ProductsDataDto.serializer(),
            )
            val bestSellers = bestSellingResp.products?.edges?.map { it.node.toDomain() }.orEmpty()

            val enrichedGraphCollections = CollectionImageEnricher.enrichWithPopularProductImages(
                collections = rawGraphCollections,
                bestSellers = bestSellers,
                allProducts = newestProducts,
            )
            val graphNavNodes = runCatching {
                shopifyService.fetchStorefrontNavigationMenu(enrichedGraphCollections)
            }.getOrDefault(emptyList())
            val collections = CollectionImageEnricher.orderByShopMenu(
                collections = enrichedGraphCollections,
                menuHandles = graphNavNodes.map { it.collectionHandle },
                menuTitles = graphNavNodes.map { it.title },
            )

            (newestProducts + bestSellers).forEach { productCache[it.handle] = it }

            val saleProducts = (newestProducts + bestSellers)
                .distinctBy { it.id }
                .filter { it.hasDiscount }
                .take(10)

            val trendingProducts = newestProducts
                .filter { p -> p.tags.any { it.contains("trending", ignoreCase = true) || it.contains("featured", ignoreCase = true) } }
                .ifEmpty { bestSellers.drop(3).take(8).ifEmpty { newestProducts.take(8) } }

            val featuredProducts = newestProducts
                .filter { p -> p.tags.any { it.contains("featured", ignoreCase = true) || it.contains("luxury", ignoreCase = true) } }
                .ifEmpty { newestProducts.take(8) }

            val metaBanners = shopMetaResp?.metaobjects?.edges.orEmpty()
            val banners = if (metaBanners.isNotEmpty()) {
                shopMetaResp!!.toBanners(collections)
            } else {
                val websiteBanners = runCatching {
                    shopifyService.fetchStorefrontHomepageBanners(collections)
                }.getOrDefault(emptyList())
                if (websiteBanners.isNotEmpty()) {
                    websiteBanners
                } else {
                    (shopMetaResp ?: ShopAndBannersDataDto()).toBanners(collections)
                }
            }

            val showcase = HomeShowcaseData(
                banners = banners,
                collections = collections,
                newArrivals = newestProducts.take(10),
                bestSellers = bestSellers.take(10),
                trendingProducts = trendingProducts,
                featuredProducts = featuredProducts,
                saleProducts = saleProducts,
            )
            cachedShowcase = showcase
            runCatching { localStore.saveCachedHomeShowcase(showcase) }
            Result.success(showcase)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            getCachedHomeShowcase()?.let { return Result.success(it) }
            Result.failure(e)
        }
    }

    override suspend fun searchAndFilterProducts(filter: ProductFilter): Result<List<Product>> {
        return try {
            val requestedBrand = filter.brandVendor?.takeIf { it.isNotBlank() }
            val baseProducts = if (!ShopifyConfig.isConfigured) {
                when {
                    requestedBrand != null -> {
                        val slugProducts = BrandCatalog.brandSlugCandidates(requestedBrand)
                            .take(2)
                            .flatMap { slug ->
                                runCatching { shopifyService.fetchPublicCollectionProducts(slug, 100) }
                                    .getOrDefault(emptyList())
                            }
                        val fullCatalog = cachedFullPublicCatalog
                            ?: shopifyService.fetchAllPublicProductsCatalog().also {
                                if (it.isNotEmpty()) cachedFullPublicCatalog = it
                            }
                        (slugProducts + fullCatalog).distinctBy { it.id }
                    }
                    !filter.collectionHandle.isNullOrBlank() -> {
                        shopifyService.fetchPublicCollectionProducts(filter.collectionHandle, 100)
                    }
                    else -> {
                        cachedFullPublicCatalog
                            ?: shopifyService.fetchAllPublicProductsCatalog().also {
                                if (it.isNotEmpty()) cachedFullPublicCatalog = it
                            }.ifEmpty { shopifyService.fetchPublicProducts(80) }
                    }
                }
            } else if (!filter.collectionHandle.isNullOrBlank()) {
                val (sortKey, reverse) = when (filter.sortOrder) {
                    ProductSortOrder.NEWEST -> "CREATED" to true
                    ProductSortOrder.BEST_SELLING -> "BEST_SELLING" to false
                    ProductSortOrder.PRICE_LOW_TO_HIGH -> "PRICE" to false
                    ProductSortOrder.PRICE_HIGH_TO_LOW -> "PRICE" to true
                    ProductSortOrder.RELEVANCE -> "COLLECTION_DEFAULT" to false
                }
                val resp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.COLLECTION_BY_HANDLE_QUERY,
                    variables = mapOf(
                        "handle" to JsonPrimitive(filter.collectionHandle),
                        "first" to JsonPrimitive(80),
                        "sortKey" to JsonPrimitive(sortKey),
                        "reverse" to JsonPrimitive(reverse),
                    ),
                    dataSerializer = CollectionByHandleDataDto.serializer(),
                )
                resp.collection?.products?.edges?.map { it.node.toDomain() }.orEmpty()
            } else {
                val (sortKey, reverse) = when (filter.sortOrder) {
                    ProductSortOrder.NEWEST -> "CREATED_AT" to true
                    ProductSortOrder.BEST_SELLING -> "BEST_SELLING" to false
                    ProductSortOrder.PRICE_LOW_TO_HIGH -> "PRICE" to false
                    ProductSortOrder.PRICE_HIGH_TO_LOW -> "PRICE" to true
                    ProductSortOrder.RELEVANCE -> "RELEVANCE" to false
                }
                val shopifyQuery = buildShopifyQueryString(filter)
                val variables = buildMap {
                    put("first", JsonPrimitive(if (requestedBrand != null) 100 else 50))
                    put("sortKey", JsonPrimitive(sortKey))
                    put("reverse", JsonPrimitive(reverse))
                    if (!shopifyQuery.isNullOrBlank()) {
                        put("query", JsonPrimitive(shopifyQuery))
                    }
                }
                val resp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.PRODUCTS_QUERY,
                    variables = variables,
                    dataSerializer = ProductsDataDto.serializer(),
                )
                val queryProducts = resp.products?.edges?.map { it.node.toDomain() }.orEmpty()
                if (requestedBrand != null && queryProducts.isEmpty()) {
                    // Fallback to brand collection handle or unfiltered store batch if vendor query format varied
                    val slugProducts = BrandCatalog.brandSlugCandidates(requestedBrand)
                        .take(2)
                        .flatMap { slug ->
                            runCatching {
                                shopifyService.execute(
                                    query = ShopifyGraphQLQueries.COLLECTION_BY_HANDLE_QUERY,
                                    variables = mapOf(
                                        "handle" to JsonPrimitive(slug),
                                        "first" to JsonPrimitive(80),
                                        "sortKey" to JsonPrimitive("COLLECTION_DEFAULT"),
                                        "reverse" to JsonPrimitive(false),
                                    ),
                                    dataSerializer = CollectionByHandleDataDto.serializer(),
                                ).collection?.products?.edges?.map { it.node.toDomain() }.orEmpty()
                            }.getOrDefault(emptyList())
                        }
                    if (slugProducts.isNotEmpty()) {
                        slugProducts
                    } else {
                        runCatching {
                            shopifyService.execute(
                                query = ShopifyGraphQLQueries.PRODUCTS_QUERY,
                                variables = mapOf(
                                    "first" to JsonPrimitive(250),
                                    "sortKey" to JsonPrimitive("CREATED_AT"),
                                    "reverse" to JsonPrimitive(true),
                                ),
                                dataSerializer = ProductsDataDto.serializer(),
                            ).products?.edges?.map { it.node.toDomain() }.orEmpty()
                        }.getOrDefault(emptyList())
                    }
                } else {
                    queryProducts
                }
            }

            baseProducts.forEach { productCache[it.handle] = it }

            val filtered = baseProducts.filter { product ->
                val matchesBrand = requestedBrand == null ||
                    BrandCatalog.matchesProduct(product, requestedBrand)

                val matchesQuery = filter.query.isBlank() ||
                    product.title.contains(filter.query, ignoreCase = true) ||
                    product.vendor.contains(filter.query, ignoreCase = true) ||
                    product.productType.contains(filter.query, ignoreCase = true) ||
                    product.tags.any { it.contains(filter.query, ignoreCase = true) } ||
                    product.variants.any { it.sku?.contains(filter.query, ignoreCase = true) == true }

                val matchesMinPrice = filter.minPricePkr == null || product.price.amount >= filter.minPricePkr
                val matchesMaxPrice = filter.maxPricePkr == null || product.price.amount <= filter.maxPricePkr
                val matchesStock = !filter.inStockOnly || product.availableForSale

                val matchesSize = filter.selectedSize.isNullOrBlank() || product.variants.any { v ->
                    v.selectedOptions.any {
                        it.name.equals("Size", ignoreCase = true) &&
                            it.value.equals(filter.selectedSize, ignoreCase = true)
                    }
                }
                val matchesColor = filter.selectedColor.isNullOrBlank() || product.variants.any { v ->
                    v.selectedOptions.any {
                        it.name.equals("Color", ignoreCase = true) &&
                            it.value.equals(filter.selectedColor, ignoreCase = true)
                    }
                }

                matchesBrand && matchesQuery && matchesMinPrice && matchesMaxPrice && matchesStock && matchesSize && matchesColor
            }

            val sorted = when (filter.sortOrder) {
                ProductSortOrder.PRICE_LOW_TO_HIGH -> filtered.sortedBy { it.price.amount }
                ProductSortOrder.PRICE_HIGH_TO_LOW -> filtered.sortedByDescending { it.price.amount }
                else -> filtered
            }
            Result.success(sorted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProductByHandle(handle: String): Result<Product> {
        return try {
            val product = if (!ShopifyConfig.isConfigured) {
                shopifyService.fetchPublicProductByHandle(handle)
                    ?: productCache[handle]
                    ?: return Result.failure(NoSuchElementException("Product not found."))
            } else {
                val resp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.PRODUCT_BY_HANDLE_QUERY,
                    variables = mapOf("handle" to JsonPrimitive(handle)),
                    dataSerializer = ProductByHandleDataDto.serializer(),
                )
                resp.product?.toDomain()
                    ?: productCache[handle]
                    ?: return Result.failure(NoSuchElementException("Product not found."))
            }
            productCache[product.handle] = product
            Result.success(product)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            productCache[handle]?.let { return Result.success(it) }
            Result.failure(e)
        }
    }

    override fun observeRecentlyViewedHandles(): Flow<List<String>> = localStore.recentlyViewedHandles

    override suspend fun recordProductViewed(handle: String) {
        localStore.recordViewedHandle(handle)
    }

    override suspend fun getProductsByHandles(handles: List<String>): Result<List<Product>> {
        if (handles.isEmpty()) return Result.success(emptyList())
        return try {
            val results = handles.take(8).mapNotNull { handle ->
                productCache[handle] ?: getProductByHandle(handle).getOrNull()
            }
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeRecentSearches(): Flow<List<String>> = localStore.recentSearches

    override suspend fun addRecentSearch(query: String) {
        localStore.addRecentSearch(query)
    }

    override suspend fun clearRecentSearches() {
        localStore.clearRecentSearches()
    }

    private fun buildShopifyQueryString(filter: ProductFilter): String? {
        val clauses = mutableListOf<String>()
        if (!filter.brandVendor.isNullOrBlank()) {
            val clean = filter.brandVendor.trim().removeSuffix("*").replace("'", "").replace("\"", "")
            if (clean.isNotBlank()) {
                clauses += "(vendor:'$clean' OR tag:'$clean' OR $clean)"
            }
        }
        if (filter.query.isNotBlank()) {
            val escaped = filter.query.trim().replace("\"", "")
            clauses += "($escaped OR vendor:'$escaped' OR sku:$escaped)"
        }
        if (filter.inStockOnly) {
            clauses += "available_for_sale:true"
        }
        return clauses.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
    }
}
