package com.example.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.shopify.ShopifyConfigMissingException
import com.example.domain.model.Product
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ShoppingCart
import com.example.domain.model.UiState
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CartRepository
import com.example.domain.repository.HomeShowcaseData
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.WishlistRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiData(
    val showcase: HomeShowcaseData,
    val recentlyViewed: List<Product>,
)

sealed interface HomeEvent {
    data class ShowMessage(val message: String) : HomeEvent
    data class NavigateToProduct(val handle: String) : HomeEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val wishlistRepository: WishlistRepository,
    private val reviewRepository: ReviewRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<HomeUiData>>(UiState.Loading)
    val uiState: StateFlow<UiState<HomeUiData>> = _uiState.asStateFlow()

    private val _isBackgroundRefreshing = MutableStateFlow(false)
    val isBackgroundRefreshing: StateFlow<Boolean> = _isBackgroundRefreshing.asStateFlow()

    private val _ratingSummaries = MutableStateFlow<Map<String, ProductRatingSummary>>(emptyMap())
    val ratingSummaries: StateFlow<Map<String, ProductRatingSummary>> = _ratingSummaries.asStateFlow()

    private val _events = MutableSharedFlow<HomeEvent>()
    val events = _events.asSharedFlow()

    private val currentUserId = authRepository.authUserFlow.map { it?.uid }

    val wishlistHandles: StateFlow<Set<String>> = currentUserId
        .flatMapLatest { uid -> wishlistRepository.observeWishlist(uid) }
        .map { items -> items.map { it.productHandle }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val cart: StateFlow<ShoppingCart> = cartRepository.cart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShoppingCart())

    private val recentlyViewedHandles = productRepository.observeRecentlyViewedHandles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val cached = productRepository.getCachedHomeShowcase()
            if (cached != null) {
                val recent = productRepository.getProductsByHandles(recentlyViewedHandles.value)
                    .getOrDefault(emptyList())
                _uiState.value = UiState.Success(HomeUiData(showcase = cached, recentlyViewed = recent))
                loadRatingsForShowcase(cached, recent)
            }
            loadHome(forceRefresh = true, preserveVisibleContent = cached != null)
        }
        viewModelScope.launch {
            recentlyViewedHandles.collect { handles ->
                val current = (_uiState.value as? UiState.Success)?.data ?: return@collect
                val recentProducts = productRepository.getProductsByHandles(handles).getOrDefault(emptyList())
                _uiState.value = UiState.Success(current.copy(recentlyViewed = recentProducts))
            }
        }
    }

    fun loadHome(forceRefresh: Boolean = true, preserveVisibleContent: Boolean = false) {
        viewModelScope.launch {
            val hasVisibleData = preserveVisibleContent && _uiState.value is UiState.Success
            if (hasVisibleData) {
                _isBackgroundRefreshing.value = true
            } else {
                _uiState.value = UiState.Loading
            }

            productRepository.getHomeShowcase(forceRefresh).fold(
                onSuccess = { showcase ->
                    val recent = productRepository.getProductsByHandles(recentlyViewedHandles.value)
                        .getOrDefault(emptyList())
                    _uiState.value = UiState.Success(
                        HomeUiData(showcase = showcase, recentlyViewed = recent)
                    )
                    _isBackgroundRefreshing.value = false
                    loadRatingsForShowcase(showcase, recent)
                },
                onFailure = { error ->
                    _isBackgroundRefreshing.value = false
                    if (!hasVisibleData) {
                        _uiState.value = UiState.Error(
                            message = error.localizedMessage ?: "Failed to load Dawood Designers storefront.",
                            isConfigMissing = error is ShopifyConfigMissingException,
                        )
                    }
                },
            )
        }
    }

    private fun loadRatingsForShowcase(showcase: HomeShowcaseData, recent: List<Product>) {
        val handles = (
            showcase.newArrivals +
                showcase.bestSellers +
                showcase.trendingProducts +
                showcase.featuredProducts +
                showcase.saleProducts +
                recent
            ).map { it.handle }.distinct()
        if (handles.isEmpty()) return
        viewModelScope.launch {
            val summaries = reviewRepository.getRatingSummaries(handles)
            if (summaries.isNotEmpty()) {
                _ratingSummaries.value = _ratingSummaries.value + summaries
            }
        }
    }

    fun toggleWishlist(userId: String?, product: Product) {
        viewModelScope.launch {
            wishlistRepository.toggleWishlist(userId, product).fold(
                onSuccess = { added ->
                    val msg = if (added) "Saved to wishlist" else "Removed from wishlist"
                    _events.emit(HomeEvent.ShowMessage(msg))
                },
                onFailure = { err ->
                    _events.emit(HomeEvent.ShowMessage(err.localizedMessage ?: "Could not update wishlist"))
                },
            )
        }
    }

    fun quickAddToCart(product: Product) {
        val availableVariants = product.variants.filter { it.availableForSale }
        if (availableVariants.size == 1 && product.options.all { it.values.size <= 1 }) {
            viewModelScope.launch {
                cartRepository.addToCart(availableVariants.first().id, 1).fold(
                    onSuccess = {
                        _events.emit(HomeEvent.ShowMessage("${product.title} added to bag"))
                    },
                    onFailure = { err ->
                        _events.emit(HomeEvent.ShowMessage(err.localizedMessage ?: "Failed to add item"))
                    },
                )
            }
        } else {
            viewModelScope.launch {
                _events.emit(HomeEvent.NavigateToProduct(product.handle))
            }
        }
    }
}
