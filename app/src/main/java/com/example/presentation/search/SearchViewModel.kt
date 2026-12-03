package com.example.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.shopify.ShopifyConfigMissingException
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductSortOrder
import com.example.domain.model.UiState
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.ReviewRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(
    private val productRepository: ProductRepository,
    private val reviewRepository: ReviewRepository,
) : ViewModel() {

    private val _filter = MutableStateFlow(ProductFilter(sortOrder = ProductSortOrder.RELEVANCE))
    val filter: StateFlow<ProductFilter> = _filter.asStateFlow()

    private val _resultsState = MutableStateFlow<UiState<List<Product>>>(UiState.Success(emptyList()))
    val resultsState: StateFlow<UiState<List<Product>>> = _resultsState.asStateFlow()

    private val _ratingSummaries = MutableStateFlow<Map<String, ProductRatingSummary>>(emptyMap())
    val ratingSummaries: StateFlow<Map<String, ProductRatingSummary>> = _ratingSummaries.asStateFlow()

    private val _hasSearched = MutableStateFlow(false)
    val hasSearched: StateFlow<Boolean> = _hasSearched.asStateFlow()

    val recentSearches: StateFlow<List<String>> = productRepository.observeRecentSearches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val popularSearches = listOf(
        "Sapphire",
        "Gul Ahmed",
        "Maria B",
        "Khaadi",
        "Nishat",
        "Alkaram",
        "Zellbury",
        "Unstitched 3PC",
    )

    private var searchJob: Job? = null

    fun onQueryChanged(query: String) {
        _filter.value = _filter.value.copy(query = query)
        searchJob?.cancel()
        if (query.trim().length >= 2) {
            searchJob = viewModelScope.launch {
                delay(350)
                executeSearch(saveHistory = false)
            }
        }
    }

    fun submitSearch(query: String = _filter.value.query) {
        _filter.value = _filter.value.copy(query = query)
        searchJob?.cancel()
        viewModelScope.launch {
            if (query.isNotBlank()) {
                productRepository.addRecentSearch(query)
            }
            executeSearch(saveHistory = false)
        }
    }

    fun updateFilters(
        sortOrder: ProductSortOrder = _filter.value.sortOrder,
        inStockOnly: Boolean = _filter.value.inStockOnly,
        selectedSize: String? = _filter.value.selectedSize,
        selectedColor: String? = _filter.value.selectedColor,
        minPricePkr: Double? = _filter.value.minPricePkr,
        maxPricePkr: Double? = _filter.value.maxPricePkr,
    ) {
        _filter.value = _filter.value.copy(
            sortOrder = sortOrder,
            inStockOnly = inStockOnly,
            selectedSize = selectedSize,
            selectedColor = selectedColor,
            minPricePkr = minPricePkr,
            maxPricePkr = maxPricePkr,
        )
        viewModelScope.launch {
            executeSearch(saveHistory = false)
        }
    }

    fun resetFilters() {
        _filter.value = ProductFilter(query = _filter.value.query, sortOrder = ProductSortOrder.RELEVANCE)
        viewModelScope.launch {
            executeSearch(saveHistory = false)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            productRepository.clearRecentSearches()
        }
    }

    private suspend fun executeSearch(saveHistory: Boolean) {
        _hasSearched.value = true
        _resultsState.value = UiState.Loading
        if (saveHistory && _filter.value.query.isNotBlank()) {
            productRepository.addRecentSearch(_filter.value.query)
        }
        productRepository.searchAndFilterProducts(_filter.value).fold(
            onSuccess = { products ->
                _resultsState.value = UiState.Success(products)
                val handles = products.map { it.handle }.distinct()
                if (handles.isNotEmpty()) {
                    viewModelScope.launch {
                        val summaries = reviewRepository.getRatingSummaries(handles)
                        if (summaries.isNotEmpty()) {
                            _ratingSummaries.value = _ratingSummaries.value + summaries
                        }
                    }
                }
            },
            onFailure = { err ->
                _resultsState.value = UiState.Error(
                    message = err.localizedMessage ?: "Search failed.",
                    isConfigMissing = err is ShopifyConfigMissingException,
                )
            },
        )
    }
}
