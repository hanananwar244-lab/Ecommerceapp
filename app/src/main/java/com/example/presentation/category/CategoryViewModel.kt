package com.example.presentation.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.shopify.ShopifyConfigMissingException
import com.example.domain.model.CategoryMenuNode
import com.example.domain.model.CategorySubItem
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductSortOrder
import com.example.domain.model.StoreCollection
import com.example.domain.model.UiState
import com.example.domain.repository.CollectionRepository
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.ReviewRepository
import com.example.utils.BrandCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProductListingData(
    val collectionHandle: String = "",
    val brandName: String = "",
    val collectionTitle: String,
    val collectionDescription: String,
    val allProducts: List<Product> = emptyList(),
    val products: List<Product>,
    val relatedSubcategories: List<CategorySubItem> = emptyList(),
    val activeSubcategoryLabel: String? = null,
)

class CategoryViewModel(
    private val collectionRepository: CollectionRepository,
    private val productRepository: ProductRepository,
    private val reviewRepository: ReviewRepository,
) : ViewModel() {

    private val _collectionsState = MutableStateFlow<UiState<List<StoreCollection>>>(UiState.Loading)
    val collectionsState: StateFlow<UiState<List<StoreCollection>>> = _collectionsState.asStateFlow()

    private val _menuState = MutableStateFlow<UiState<List<CategoryMenuNode>>>(UiState.Loading)
    val menuState: StateFlow<UiState<List<CategoryMenuNode>>> = _menuState.asStateFlow()

    private val _listingState = MutableStateFlow<UiState<ProductListingData>>(UiState.Loading)
    val listingState: StateFlow<UiState<ProductListingData>> = _listingState.asStateFlow()

    private val _activeFilter = MutableStateFlow(ProductFilter())
    val activeFilter: StateFlow<ProductFilter> = _activeFilter.asStateFlow()

    private val _ratingSummariesState = MutableStateFlow<Map<String, ProductRatingSummary>>(emptyMap())
    val ratingSummariesState: StateFlow<Map<String, ProductRatingSummary>> = _ratingSummariesState.asStateFlow()

    private var lastListingRouteKey: String? = null
    private var baseCollectionHandle: String? = null
    private var baseBrandName: String? = null
    private var baseCollectionTitle: String = "All Collections"
    private var baseCollectionDescription: String =
        "Explore Dawood Designers couture, stitched, and unstitched ensembles."
    private var cachedBaseProducts: List<Product> = emptyList()
    private var activeSubcategoryLabel: String? = null

    init {
        loadCollections()
        loadCategoryMenu()
    }

    fun loadCollections(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _collectionsState.value = UiState.Loading
            collectionRepository.getCollections(forceRefresh).fold(
                onSuccess = { cols -> _collectionsState.value = UiState.Success(cols) },
                onFailure = { err ->
                    _collectionsState.value = UiState.Error(
                        message = err.localizedMessage ?: "Failed to load collections.",
                        isConfigMissing = err is ShopifyConfigMissingException,
                    )
                },
            )
        }
    }

    fun loadCategoryMenu(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _menuState.value = UiState.Loading
            collectionRepository.getCategoryMenu(forceRefresh).fold(
                onSuccess = { nodes -> _menuState.value = UiState.Success(nodes) },
                onFailure = { err ->
                    _menuState.value = UiState.Error(
                        message = err.localizedMessage ?: "Failed to load category menu.",
                        isConfigMissing = err is ShopifyConfigMissingException,
                    )
                },
            )
        }
    }

    fun ensureListingLoaded(
        collectionHandle: String?,
        collectionTitle: String?,
        queryFilter: String = "",
        brandName: String = "",
    ) {
        val routeKey = "${collectionHandle.orEmpty()}|$brandName|${collectionTitle.orEmpty()}|$queryFilter"
        if (lastListingRouteKey == routeKey && _listingState.value is UiState.Success) {
            return
        }
        lastListingRouteKey = routeKey
        cachedBaseProducts = emptyList()
        baseCollectionHandle = collectionHandle?.takeIf { it.isNotBlank() }
        baseBrandName = brandName.takeIf { it.isNotBlank() }
        baseCollectionTitle = collectionTitle?.takeIf { it.isNotBlank() } ?: baseBrandName ?: "Collections"
        activeSubcategoryLabel = queryFilter.takeIf { it.isNotBlank() }
        loadProductListing(
            collectionHandle = baseCollectionHandle,
            brandName = baseBrandName,
            titleOverride = baseCollectionTitle,
            queryFilter = queryFilter,
            sortOrder = ProductSortOrder.NEWEST,
            inStockOnly = false,
            minPricePkr = null,
            maxPricePkr = null,
            selectedSize = null,
            selectedColor = null,
            forceReload = true,
        )
    }

    fun selectSubcategory(sub: CategorySubItem?) {
        val targetHandle = sub?.collectionHandle?.takeIf { it.isNotBlank() }
        if (sub == null) {
            activeSubcategoryLabel = null
            val restoredHandle = baseCollectionHandle
            if (restoredHandle != _activeFilter.value.collectionHandle) {
                loadProductListing(
                    collectionHandle = restoredHandle,
                    titleOverride = baseCollectionTitle,
                    queryFilter = "",
                    forceReload = true,
                )
            } else {
                loadProductListing(
                    collectionHandle = restoredHandle,
                    titleOverride = baseCollectionTitle,
                    queryFilter = "",
                    forceReload = false,
                )
            }
            return
        }

        activeSubcategoryLabel = sub.title
        val currentBase = baseCollectionHandle
        if (targetHandle != null &&
            !targetHandle.equals(currentBase, ignoreCase = true) &&
            sub.queryFilter.isBlank()
        ) {
            loadProductListing(
                collectionHandle = targetHandle,
                titleOverride = baseCollectionTitle,
                queryFilter = "",
                forceReload = true,
            )
        } else {
            val query = sub.queryFilter.ifBlank { sub.title }
            loadProductListing(
                collectionHandle = baseCollectionHandle,
                titleOverride = baseCollectionTitle,
                queryFilter = query,
                forceReload = false,
            )
        }
    }

    fun loadProductListing(
        collectionHandle: String?,
        titleOverride: String?,
        brandName: String? = baseBrandName,
        queryFilter: String = _activeFilter.value.query,
        sortOrder: ProductSortOrder = _activeFilter.value.sortOrder,
        inStockOnly: Boolean = _activeFilter.value.inStockOnly,
        minPricePkr: Double? = _activeFilter.value.minPricePkr,
        maxPricePkr: Double? = _activeFilter.value.maxPricePkr,
        selectedSize: String? = _activeFilter.value.selectedSize,
        selectedColor: String? = _activeFilter.value.selectedColor,
        forceReload: Boolean = false,
        resetSubcategory: Boolean = false,
    ) {
        if (resetSubcategory) {
            activeSubcategoryLabel = null
        }

        val normalizedHandle = collectionHandle?.takeIf { it.isNotBlank() }
        val normalizedBrand = brandName?.takeIf { it.isNotBlank() }
        val nextFilter = ProductFilter(
            query = queryFilter,
            collectionHandle = normalizedHandle,
            brandVendor = normalizedBrand,
            sortOrder = sortOrder,
            inStockOnly = inStockOnly,
            minPricePkr = minPricePkr,
            maxPricePkr = maxPricePkr,
            selectedSize = selectedSize,
            selectedColor = selectedColor,
        )
        _activeFilter.value = nextFilter

        val existingSuccess = _listingState.value as? UiState.Success
        if (!forceReload &&
            cachedBaseProducts.isNotEmpty() &&
            existingSuccess != null &&
            existingSuccess.data.collectionHandle == normalizedHandle.orEmpty() &&
            existingSuccess.data.brandName == normalizedBrand.orEmpty()
        ) {
            val filtered = applyClientFilters(cachedBaseProducts, nextFilter)
            _listingState.value = UiState.Success(
                existingSuccess.data.copy(
                    products = filtered,
                    activeSubcategoryLabel = activeSubcategoryLabel,
                )
            )
            return
        }

        viewModelScope.launch {
            _listingState.value = UiState.Loading
            if (normalizedHandle != null && normalizedBrand == null) {
                collectionRepository.getCollectionWithProducts(normalizedHandle, nextFilter).fold(
                    onSuccess = { (collection, products) ->
                        if (normalizedHandle == baseCollectionHandle || cachedBaseProducts.isEmpty()) {
                            cachedBaseProducts = products
                            baseCollectionDescription = collection.description
                        }
                        val filtered = applyClientFilters(products, nextFilter)
                        val subcategories = deriveSubcategories(
                            collectionHandle = baseCollectionHandle ?: normalizedHandle,
                            collectionTitle = titleOverride ?: collection.title,
                            products = cachedBaseProducts.ifEmpty { products },
                        )
                        _listingState.value = UiState.Success(
                            ProductListingData(
                                collectionHandle = normalizedHandle,
                                brandName = "",
                                collectionTitle = titleOverride ?: collection.title,
                                collectionDescription = collection.description,
                                allProducts = cachedBaseProducts.ifEmpty { products },
                                products = filtered,
                                relatedSubcategories = subcategories,
                                activeSubcategoryLabel = activeSubcategoryLabel,
                            )
                        )
                        loadRatingsForProducts(filtered)
                    },
                    onFailure = { err ->
                        _listingState.value = UiState.Error(
                            message = err.localizedMessage ?: "Failed to load collection products.",
                            isConfigMissing = err is ShopifyConfigMissingException,
                        )
                    },
                )
            } else {
                productRepository.searchAndFilterProducts(nextFilter).fold(
                    onSuccess = { products ->
                        cachedBaseProducts = products
                        val title = titleOverride ?: normalizedBrand ?: "All Collections"
                        val subcategories = deriveSubcategories(
                            collectionHandle = "",
                            collectionTitle = title,
                            products = products,
                        )
                        _listingState.value = UiState.Success(
                            ProductListingData(
                                collectionHandle = "",
                                brandName = normalizedBrand.orEmpty(),
                                collectionTitle = title,
                                collectionDescription = if (normalizedBrand != null) {
                                    "Verified designer collection from $normalizedBrand"
                                } else {
                                    baseCollectionDescription
                                },
                                allProducts = products,
                                products = products,
                                relatedSubcategories = subcategories,
                                activeSubcategoryLabel = activeSubcategoryLabel,
                            )
                        )
                        loadRatingsForProducts(products)
                    },
                    onFailure = { err ->
                        _listingState.value = UiState.Error(
                            message = err.localizedMessage ?: "Failed to load products.",
                            isConfigMissing = err is ShopifyConfigMissingException,
                        )
                    },
                )
            }
        }
    }

    private fun deriveSubcategories(
        collectionHandle: String,
        collectionTitle: String,
        products: List<Product>,
    ): List<CategorySubItem> {
        val menuNodes = (_menuState.value as? UiState.Success)?.data.orEmpty()
        val matchedNode = menuNodes.firstOrNull { node ->
            (collectionHandle.isNotBlank() && node.collectionHandle.equals(collectionHandle, ignoreCase = true)) ||
                node.title.equals(collectionTitle, ignoreCase = true)
        }
        val fromMenu = matchedNode?.subcategories.orEmpty()
        val fromTypes = products.map { it.productType.trim() }
            .filter { it.length >= 3 && !it.equals(collectionTitle, ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .take(8)
            .map { type ->
                CategorySubItem(
                    id = "type_${type.lowercase()}",
                    title = type,
                    collectionHandle = collectionHandle,
                    queryFilter = type,
                )
            }

        return (fromMenu + fromTypes)
            .distinctBy { it.title.trim().lowercase() }
            .take(10)
    }

    private fun loadRatingsForProducts(products: List<Product>) {
        val handles = products.map { it.handle }.distinct()
        if (handles.isEmpty()) return
        viewModelScope.launch {
            val summaries = reviewRepository.getRatingSummaries(handles)
            if (summaries.isNotEmpty()) {
                _ratingSummariesState.value = _ratingSummariesState.value + summaries
            }
        }
    }

    private fun applyClientFilters(products: List<Product>, filter: ProductFilter): List<Product> {
        val brand = filter.brandVendor?.takeIf { it.isNotBlank() }
        val filtered = products.filter { p ->
            val okBrand = brand == null || BrandCatalog.matchesProduct(p, brand)
            val okQuery = filter.query.isBlank() ||
                p.title.contains(filter.query, ignoreCase = true) ||
                p.vendor.contains(filter.query, ignoreCase = true) ||
                p.productType.contains(filter.query, ignoreCase = true) ||
                p.tags.any { it.contains(filter.query, ignoreCase = true) }
            val okStock = !filter.inStockOnly || p.availableForSale
            val okMin = filter.minPricePkr == null || p.price.amount >= filter.minPricePkr
            val okMax = filter.maxPricePkr == null || p.price.amount <= filter.maxPricePkr
            val okSize = filter.selectedSize.isNullOrBlank() || p.variants.any { v ->
                v.selectedOptions.any {
                    it.name.equals("Size", ignoreCase = true) &&
                        it.value.equals(filter.selectedSize, ignoreCase = true)
                }
            }
            val okColor = filter.selectedColor.isNullOrBlank() || p.variants.any { v ->
                v.selectedOptions.any {
                    it.name.equals("Color", ignoreCase = true) &&
                        it.value.equals(filter.selectedColor, ignoreCase = true)
                }
            }
            okBrand && okQuery && okStock && okMin && okMax && okSize && okColor
        }
        return when (filter.sortOrder) {
            ProductSortOrder.PRICE_LOW_TO_HIGH -> filtered.sortedBy { it.price.amount }
            ProductSortOrder.PRICE_HIGH_TO_LOW -> filtered.sortedByDescending { it.price.amount }
            else -> filtered
        }
    }
}
