package com.example.data.repository

import com.example.data.remote.shopify.CollectionByHandleDataDto
import com.example.data.remote.shopify.CollectionsDataDto
import com.example.data.remote.shopify.MenuDataDto
import com.example.data.remote.shopify.MenuItemDto
import com.example.data.remote.shopify.ShopifyGraphQLQueries
import com.example.data.remote.shopify.ShopifyMappers.toDomain
import com.example.data.remote.shopify.ShopifyService
import com.example.domain.model.CategoryMenuNode
import com.example.domain.model.CategorySubItem
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductSortOrder
import com.example.domain.model.StoreCollection
import com.example.domain.repository.CollectionRepository
import com.example.utils.CollectionImageEnricher
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonPrimitive

class ShopifyCollectionRepository(
    private val shopifyService: ShopifyService,
) : CollectionRepository {

    private var cachedCollections: List<StoreCollection>? = null
    private var cachedMenuNodes: List<CategoryMenuNode>? = null

    override suspend fun getCollections(forceRefresh: Boolean): Result<List<StoreCollection>> {
        if (!forceRefresh) {
            cachedCollections?.let { return Result.success(it) }
        }
        return try {
            val enriched = if (!ShopifyConfig.isConfigured) {
                val raw = shopifyService.fetchPublicCollections(100)
                val bestSellingByCollection = runCatching {
                    shopifyService.fetchPublicBestSellingProductImagesByCollection(
                        handles = raw.map { it.handle },
                        maxCollections = 24,
                    )
                }.getOrDefault(emptyMap())
                val products = runCatching { shopifyService.fetchPublicProducts(60) }.getOrDefault(emptyList())
                CollectionImageEnricher.enrichWithPopularProductImages(
                    collections = raw,
                    bestSellingImageByHandle = bestSellingByCollection,
                    allProducts = products,
                )
            } else {
                val resp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.COLLECTIONS_QUERY,
                    variables = mapOf("first" to JsonPrimitive(100)),
                    dataSerializer = CollectionsDataDto.serializer(),
                )
                resp.collections?.edges?.map { it.node.toDomain() }.orEmpty()
            }
            val navNodes = runCatching {
                shopifyService.fetchStorefrontNavigationMenu(enriched)
            }.getOrDefault(emptyList())
            val collections = CollectionImageEnricher.orderByShopMenu(
                collections = enriched,
                menuHandles = navNodes.map { it.collectionHandle },
                menuTitles = navNodes.map { it.title },
            )
            cachedCollections = collections
            Result.success(collections)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            cachedCollections?.let { return Result.success(it) }
            Result.failure(e)
        }
    }

    override suspend fun getCategoryMenu(forceRefresh: Boolean): Result<List<CategoryMenuNode>> {
        if (!forceRefresh) {
            cachedMenuNodes?.let { return Result.success(it) }
        }
        return try {
            val collections = getCollections(forceRefresh = forceRefresh).getOrDefault(emptyList())
            val collectionMap = collections.associateBy { it.handle.lowercase() }

            val rawMenuNodes = mutableListOf<CategoryMenuNode>()

            if (ShopifyConfig.isConfigured) {
                for (menuHandle in listOf("main-menu", "categories", "header-menu")) {
                    val menuResp = runCatching {
                        shopifyService.execute(
                            query = ShopifyGraphQLQueries.MENU_QUERY,
                            variables = mapOf("handle" to JsonPrimitive(menuHandle)),
                            dataSerializer = MenuDataDto.serializer(),
                        )
                    }.getOrNull()
                    val items = menuResp?.menu?.items.orEmpty()
                    if (items.isNotEmpty()) {
                        rawMenuNodes += mapGraphQlMenuItems(items, collectionMap)
                        break
                    }
                }
            }

            if (rawMenuNodes.isEmpty()) {
                val htmlNodes = runCatching {
                    shopifyService.fetchStorefrontNavigationMenu(collections)
                }.getOrDefault(emptyList())
                rawMenuNodes += htmlNodes
            }

            // Ensure every live Shopify collection is represented and dynamically enrich
            // productType subcategories from live products where nested menu items are absent.
            val liveProducts = if (!ShopifyConfig.isConfigured) {
                runCatching { shopifyService.fetchPublicProducts(100) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val representedHandles = mutableSetOf<String>()
            val merged = rawMenuNodes.map { node ->
                if (node.collectionHandle.isNotBlank()) {
                    representedHandles += node.collectionHandle.lowercase()
                }
                node.subcategories.forEach { sub ->
                    if (sub.collectionHandle.isNotBlank() && sub.queryFilter.isBlank()) {
                        representedHandles += sub.collectionHandle.lowercase()
                    }
                }
                node
            }.toMutableList()

            collections.forEach { col ->
                if (col.handle.isNotBlank() && representedHandles.add(col.handle.lowercase())) {
                    val dynamicSubs = deriveProductTypeSubcategories(col, liveProducts)
                    merged += CategoryMenuNode(
                        id = col.id.ifBlank { "col_${col.handle}" },
                        title = col.title,
                        collectionHandle = col.handle,
                        imageUrl = col.imageUrl,
                        productCount = col.productCount,
                        subcategories = dynamicSubs,
                    )
                }
            }

            val finalized = merged.filter { it.title.isNotBlank() }
            cachedMenuNodes = finalized
            Result.success(finalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            cachedMenuNodes?.let { return Result.success(it) }
            Result.failure(e)
        }
    }

    override suspend fun getCollectionWithProducts(
        handle: String,
        filter: ProductFilter,
    ): Result<Pair<StoreCollection, List<Product>>> {
        return try {
            if (!ShopifyConfig.isConfigured) {
                val allCols = cachedCollections ?: runCatching { shopifyService.fetchPublicCollections(100) }
                    .getOrDefault(emptyList())
                    .also { cachedCollections = it }
                val col = allCols.firstOrNull { it.handle == handle }
                    ?: StoreCollection(id = handle, handle = handle, title = handle, description = "")
                val products = shopifyService.fetchPublicCollectionProducts(handle, 100)
                return Result.success(col to products)
            }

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
                    "handle" to JsonPrimitive(handle),
                    "first" to JsonPrimitive(80),
                    "sortKey" to JsonPrimitive(sortKey),
                    "reverse" to JsonPrimitive(reverse),
                ),
                dataSerializer = CollectionByHandleDataDto.serializer(),
            )
            val colDto = resp.collection
                ?: return Result.failure(NoSuchElementException("Collection '$handle' not found."))
            val collection = colDto.toDomain()
            val products = colDto.products?.edges?.map { it.node.toDomain() }.orEmpty()
            Result.success(collection to products)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapGraphQlMenuItems(
        items: List<MenuItemDto>,
        collectionMap: Map<String, StoreCollection>,
    ): List<CategoryMenuNode> {
        return items.mapNotNull { item ->
            val title = item.title.trim()
            if (title.isBlank() || title.equals("Home", ignoreCase = true) || title.equals("Contact", ignoreCase = true)) {
                return@mapNotNull null
            }
            val handle = extractCollectionHandle(item.url)
            val matchedCol = handle?.let { collectionMap[it.lowercase()] }
                ?: collectionMap.values.firstOrNull { it.title.equals(title, ignoreCase = true) }

            val flattenedSubs = flattenMenuChildren(
                children = item.items,
                fallbackParentHandle = matchedCol?.handle ?: handle.orEmpty(),
                collectionMap = collectionMap,
            )

            if (matchedCol == null && handle == null && flattenedSubs.isEmpty()) {
                return@mapNotNull null
            }

            CategoryMenuNode(
                id = item.id.ifBlank { "menu_$title" },
                title = title,
                collectionHandle = matchedCol?.handle ?: handle.orEmpty(),
                imageUrl = matchedCol?.imageUrl ?: flattenedSubs.firstNotNullOfOrNull { it.imageUrl },
                productCount = matchedCol?.productCount,
                subcategories = flattenedSubs,
            )
        }
    }

    private fun flattenMenuChildren(
        children: List<MenuItemDto>,
        fallbackParentHandle: String,
        collectionMap: Map<String, StoreCollection>,
    ): List<CategorySubItem> {
        val result = mutableListOf<CategorySubItem>()
        val seen = mutableSetOf<String>()
        fun collect(list: List<MenuItemDto>) {
            list.forEach { child ->
                val childTitle = child.title.trim()
                val childHandle = extractCollectionHandle(child.url)
                val targetHandle = childHandle ?: fallbackParentHandle
                val matchedCol = childHandle?.let { collectionMap[it.lowercase()] }
                if (childTitle.isNotBlank() && (targetHandle.isNotBlank())) {
                    val key = "${targetHandle.lowercase()}|${childTitle.lowercase()}"
                    if (seen.add(key)) {
                        result += CategorySubItem(
                            id = child.id.ifBlank { "sub_$key" },
                            title = childTitle,
                            collectionHandle = targetHandle,
                            queryFilter = if (childHandle == null) childTitle else "",
                            imageUrl = matchedCol?.imageUrl,
                        )
                    }
                }
                if (child.items.isNotEmpty()) {
                    collect(child.items)
                }
            }
        }
        collect(children)
        return result
    }

    private fun deriveProductTypeSubcategories(
        collection: StoreCollection,
        products: List<Product>,
    ): List<CategorySubItem> {
        val matchingTypes = products
            .filter { p ->
                p.productType.isNotBlank() && (
                    p.title.contains(collection.title, ignoreCase = true) ||
                        p.tags.any { it.equals(collection.title, ignoreCase = true) || it.equals(collection.handle, ignoreCase = true) } ||
                        p.productType.contains(collection.title, ignoreCase = true)
                    )
            }
            .map { it.productType.trim() }
            .distinct()
            .take(8)

        return matchingTypes.mapIndexed { idx, typeName ->
            CategorySubItem(
                id = "${collection.handle}_type_$idx",
                title = typeName,
                collectionHandle = collection.handle,
                queryFilter = typeName,
                imageUrl = collection.imageUrl,
            )
        }
    }

    private fun extractCollectionHandle(url: String): String? {
        val cleaned = url.substringBefore("?").substringBefore("#").trimEnd('/')
        val match = Regex("""/collections/([a-zA-Z0-9_-]+)$""", RegexOption.IGNORE_CASE).find(cleaned)
        return match?.groupValues?.getOrNull(1)?.takeUnless { it.equals("all", ignoreCase = true) }
    }
}
