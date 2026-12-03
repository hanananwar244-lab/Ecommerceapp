package com.example.presentation.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Product
import com.example.domain.model.ProductSortOrder
import com.example.domain.model.UiState
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.ProductCard
import com.example.presentation.components.ProductGridShimmer
import com.example.presentation.components.StorefrontConfigNoticeCard

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    wishlistHandles: Set<String>,
    cartQuantity: Int,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onNavigateToCart: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val ratingSummaries by viewModel.ratingSummaries.collectAsStateWithLifecycle()
    val hasSearched by viewModel.hasSearched.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    OutlinedTextField(
                        value = filter.query,
                        onValueChange = viewModel::onQueryChanged,
                        placeholder = { Text("Search dresses, collections, fabrics...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filter.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChanged("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_input_field"),
                    )
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.testTag("search_filter_button"),
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Filters and sort")
                    }
                    IconButton(
                        onClick = onNavigateToCart,
                        modifier = Modifier.testTag("search_bag_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartQuantity > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary,
                                    ) {
                                        Text(cartQuantity.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.ShoppingBag, contentDescription = "Shopping Bag")
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ProductSortOrder.entries) { sort ->
                        val selected = filter.sortOrder == sort
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateFilters(sortOrder = sort) },
                            label = { Text(sort.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    }
                }
            }
        }

        if (!hasSearched && filter.query.isBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (recentSearches.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            TextButton(onClick = viewModel::clearHistory) {
                                Text("Clear", color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recentSearches.forEach { term ->
                                AssistChip(
                                    onClick = { viewModel.submitSearch(term) },
                                    label = { Text(term) },
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Popular at Dawood Designers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        viewModel.popularSearches.forEach { term ->
                            AssistChip(
                                onClick = { viewModel.submitSearch(term) },
                                label = { Text(term) },
                            )
                        }
                    }
                }
            }
        } else {
            when (val state = resultsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        ProductGridShimmer()
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        StorefrontConfigNoticeCard(
                            message = state.message,
                            isConfigMissing = state.isConfigMissing,
                            onRetry = { viewModel.submitSearch() },
                        )
                    }
                }

                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyStateView(
                            title = "No Matching Pieces",
                            subtitle = "Try searching another fabric or collection, or reset your filters.",
                            actionLabel = "Reset Filters",
                            onAction = viewModel::resetFilters,
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 164.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = contentPadding.calculateBottomPadding() + 92.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(state.data, key = { it.id }) { product ->
                                ProductCard(
                                    product = product,
                                    isWishlisted = product.handle in wishlistHandles,
                                    onProductClick = { onProductClick(product.handle) },
                                    onToggleWishlist = { onToggleWishlist(product) },
                                    onQuickAddToCart = null,
                                    ratingSummary = ratingSummaries[product.handle],
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var minPriceText by remember { mutableStateOf(filter.minPricePkr?.toInt()?.toString().orEmpty()) }
        var maxPriceText by remember { mutableStateOf(filter.maxPricePkr?.toInt()?.toString().orEmpty()) }
        var inStock by remember { mutableStateOf(filter.inStockOnly) }
        var selectedSize by remember { mutableStateOf(filter.selectedSize) }
        var selectedColor by remember { mutableStateOf(filter.selectedColor) }

        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Filter Ensembles", style = MaterialTheme.typography.headlineSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Available in stock only", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = minPriceText,
                        onValueChange = { minPriceText = it.filter(Char::isDigit) },
                        label = { Text("Min (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = { maxPriceText = it.filter(Char::isDigit) },
                        label = { Text("Max (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("Size", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("XS", "S", "M", "L", "XL", "Unstitched").forEach { size ->
                        FilterChip(
                            selected = selectedSize == size,
                            onClick = { selectedSize = if (selectedSize == size) null else size },
                            label = { Text(size) },
                        )
                    }
                }

                Text("Color", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Black", "Crimson", "White", "Ivory", "Emerald", "Maroon").forEach { color ->
                        FilterChip(
                            selected = selectedColor == color,
                            onClick = { selectedColor = if (selectedColor == color) null else color },
                            label = { Text(color) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.resetFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            viewModel.updateFilters(
                                inStockOnly = inStock,
                                minPricePkr = minPriceText.toDoubleOrNull(),
                                maxPricePkr = maxPriceText.toDoubleOrNull(),
                                selectedSize = selectedSize,
                                selectedColor = selectedColor,
                            )
                            showFilterSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Apply")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
