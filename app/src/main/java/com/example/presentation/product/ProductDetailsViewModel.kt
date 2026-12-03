package com.example.presentation.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.shopify.ShopifyConfigMissingException
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.domain.model.ProductVariant
import com.example.domain.model.UiState
import com.example.domain.repository.CartRepository
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.WishlistRepository
import com.example.utils.BrandAndBadgeHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProductDetailsUiData(
    val product: Product,
    val selectedOptions: Map<String, String>,
    val selectedVariant: ProductVariant?,
    val quantity: Int = 1,
    val isAddingToCart: Boolean = false,
)

sealed interface ProductDetailsEvent {
    data class ShowMessage(val message: String) : ProductDetailsEvent
    data object AddedAndNavigateToCart : ProductDetailsEvent
    data object AddedAndNavigateToCheckout : ProductDetailsEvent
}

class ProductDetailsViewModel(
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val wishlistRepository: WishlistRepository,
    private val reviewRepository: ReviewRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ProductDetailsUiData>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProductDetailsUiData>> = _uiState.asStateFlow()

    private val _reviews = MutableStateFlow<List<ProductReview>>(emptyList())
    val reviews: StateFlow<List<ProductReview>> = _reviews.asStateFlow()

    private val _ratingSummary = MutableStateFlow(ProductRatingSummary(productHandle = ""))
    val ratingSummary: StateFlow<ProductRatingSummary> = _ratingSummary.asStateFlow()

    private val _relatedProducts = MutableStateFlow<List<Product>>(emptyList())
    val relatedProducts: StateFlow<List<Product>> = _relatedProducts.asStateFlow()

    private val _relatedRatingSummaries = MutableStateFlow<Map<String, ProductRatingSummary>>(emptyMap())
    val relatedRatingSummaries: StateFlow<Map<String, ProductRatingSummary>> = _relatedRatingSummaries.asStateFlow()

    private val _isSubmittingReview = MutableStateFlow(false)
    val isSubmittingReview: StateFlow<Boolean> = _isSubmittingReview.asStateFlow()

    private val _events = MutableSharedFlow<ProductDetailsEvent>()
    val events = _events.asSharedFlow()

    private var reviewsObserverJob: Job? = null

    fun loadProduct(handle: String) {
        _ratingSummary.value = BrandAndBadgeHelper.resolveDisplayRatingSummary(handle, null)
        observeProductReviews(handle)
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            productRepository.recordProductViewed(handle)
            productRepository.getProductByHandle(handle).fold(
                onSuccess = { product ->
                    val defaultVariant = product.variants.firstOrNull { it.availableForSale }
                        ?: product.variants.firstOrNull()
                    val initialOptions = defaultVariant?.selectedOptions
                        ?.associate { it.name to it.value }
                        .orEmpty()
                    _uiState.value = UiState.Success(
                        ProductDetailsUiData(
                            product = product,
                            selectedOptions = initialOptions,
                            selectedVariant = defaultVariant,
                            quantity = 1,
                        )
                    )
                    loadRelatedProducts(product)
                },
                onFailure = { err ->
                    _uiState.value = UiState.Error(
                        message = err.localizedMessage ?: "Failed to load product details.",
                        isConfigMissing = err is ShopifyConfigMissingException,
                    )
                },
            )
        }
    }

    private fun observeProductReviews(handle: String) {
        reviewsObserverJob?.cancel()
        reviewsObserverJob = viewModelScope.launch {
            reviewRepository.observeReviews(handle).collect { list ->
                _reviews.value = list
                val realSummary = BrandAndBadgeHelper.computeRatingSummary(
                    productHandle = handle,
                    ratings = list.map { it.rating },
                )
                _ratingSummary.value = BrandAndBadgeHelper.resolveDisplayRatingSummary(
                    productHandle = handle,
                    realSummary = realSummary,
                )
            }
        }
    }

    private fun loadRelatedProducts(product: Product) {
        viewModelScope.launch {
            val collectionHandle = product.collections.firstOrNull()
            val primary = productRepository.searchAndFilterProducts(
                ProductFilter(collectionHandle = collectionHandle)
            ).getOrDefault(emptyList())
                .filter { it.handle != product.handle }

            val resolved = if (primary.size >= 4) {
                primary.take(8)
            } else {
                val fallback = productRepository.getHomeShowcase(forceRefresh = false)
                    .getOrNull()
                    ?.let { it.featuredProducts + it.newArrivals }
                    .orEmpty()
                    .filter { it.handle != product.handle }
                (primary + fallback).distinctBy { it.handle }.take(8)
            }
            _relatedProducts.value = resolved
            if (resolved.isNotEmpty()) {
                _relatedRatingSummaries.value = runCatching {
                    reviewRepository.getRatingSummaries(resolved.map { it.handle })
                }.getOrDefault(emptyMap())
            }
        }
    }

    fun selectOption(optionName: String, value: String) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        val nextOptions = current.selectedOptions.toMutableMap().apply {
            put(optionName, value)
        }
        val matchedVariant = current.product.variants.firstOrNull { variant ->
            nextOptions.all { (key, selectedVal) ->
                variant.selectedOptions.any { it.name == key && it.value == selectedVal }
            }
        }
        _uiState.value = UiState.Success(
            current.copy(
                selectedOptions = nextOptions,
                selectedVariant = matchedVariant,
                quantity = 1,
            )
        )
    }

    fun updateQuantity(delta: Int) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        val maxQty = current.selectedVariant?.quantityAvailable?.takeIf { it > 0 } ?: 10
        val next = (current.quantity + delta).coerceIn(1, maxQty)
        _uiState.value = UiState.Success(current.copy(quantity = next))
    }

    fun addToCart(buyNow: Boolean = false) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        val variant = current.selectedVariant
        if (variant == null || !variant.availableForSale || !current.product.availableForSale) {
            viewModelScope.launch {
                _events.emit(ProductDetailsEvent.ShowMessage("Selected option is currently unavailable."))
            }
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Success(current.copy(isAddingToCart = true))
            cartRepository.addToCart(variant.id, current.quantity).fold(
                onSuccess = {
                    _uiState.value = UiState.Success(current.copy(isAddingToCart = false))
                    if (buyNow) {
                        _events.emit(ProductDetailsEvent.AddedAndNavigateToCheckout)
                    } else {
                        _events.emit(ProductDetailsEvent.ShowMessage("Added to shopping bag"))
                    }
                },
                onFailure = { err ->
                    _uiState.value = UiState.Success(current.copy(isAddingToCart = false))
                    _events.emit(
                        ProductDetailsEvent.ShowMessage(err.localizedMessage ?: "Unable to add item to bag.")
                    )
                },
            )
        }
    }

    fun toggleWishlist(userId: String?) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        toggleWishlistForProduct(userId, current.product)
    }

    fun toggleWishlistForProduct(userId: String?, product: Product) {
        viewModelScope.launch {
            wishlistRepository.toggleWishlist(userId, product).fold(
                onSuccess = { added ->
                    _events.emit(
                        ProductDetailsEvent.ShowMessage(
                            if (added) "Saved to wishlist" else "Removed from wishlist"
                        )
                    )
                },
                onFailure = { err ->
                    _events.emit(
                        ProductDetailsEvent.ShowMessage(err.localizedMessage ?: "Wishlist update failed.")
                    )
                },
            )
        }
    }

    fun submitReview(
        rating: Int,
        comment: String,
        photoUrls: List<String> = emptyList(),
        fabricAspects: List<String> = emptyList(),
        onSubmitted: () -> Unit = {},
    ) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isSubmittingReview.value = true
            reviewRepository.submitReview(
                productHandle = current.product.handle,
                productTitle = current.product.title,
                rating = rating,
                comment = comment,
                photoUrls = photoUrls,
                fabricAspects = fabricAspects,
            ).fold(
                onSuccess = {
                    _isSubmittingReview.value = false
                    _events.emit(ProductDetailsEvent.ShowMessage("Thank you! Your review has been published."))
                    onSubmitted()
                },
                onFailure = { err ->
                    _isSubmittingReview.value = false
                    _events.emit(
                        ProductDetailsEvent.ShowMessage(err.localizedMessage ?: "Could not publish review.")
                    )
                },
            )
        }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            reviewRepository.deleteReview(reviewId).fold(
                onSuccess = {
                    _events.emit(ProductDetailsEvent.ShowMessage("Review removed"))
                },
                onFailure = { err ->
                    _events.emit(
                        ProductDetailsEvent.ShowMessage(err.localizedMessage ?: "Could not remove review.")
                    )
                },
            )
        }
    }
}
