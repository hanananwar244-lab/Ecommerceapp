package com.example.presentation.category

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Product
import com.example.domain.model.ProductSortOrder
import com.example.domain.model.UiState
import com.example.presentation.components.BrandLogoEmblem
import com.example.presentation.components.BrandLogoTile
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.ProductCard
import com.example.presentation.components.ProductGridShimmer
import com.example.presentation.components.StorefrontConfigNoticeCard
import com.example.ui.theme.VerifiedTickBlue
import com.example.utils.BrandCatalog

@Composable
fun BrandsScreen(
    cartQuantity: Int = 0,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onBrandClick: (brandName: String) -> Unit,
    onSearchClick: () -> Unit,
    onCartClick: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedLetter by remember { mutableStateOf<Char?>(null) }

    val featuredBrands = remember { BrandCatalog.featuredFlagshipBrands }
    val letters = remember { BrandCatalog.alphabetLetters }

    val filteredGroups = remember(searchQuery, selectedLetter) {
        val trimmed = searchQuery.trim()
        BrandCatalog.brandsGroupedByLetter
            .filterKeys { letter -> selectedLetter == null || letter == selectedLetter }
            .mapValues { (_, list) ->
                if (trimmed.isBlank()) list
                else list.filter { brand ->
                    brand.name.contains(trimmed, ignoreCase = true) ||
                        brand.searchAliases.any { it.contains(trimmed, ignoreCase = true) }
                }
            }
            .filterValues { it.isNotEmpty() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (showBackButton) 8.dp else 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("brands_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = "All Brands",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "All brands verified",
                                    tint = VerifiedTickBlue,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "${BrandCatalog.allBrands.size} Verified Designer Houses • A–Z",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSearchClick,
                            modifier = Modifier.testTag("brands_search_button"),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search store")
                        }
                        IconButton(
                            onClick = onCartClick,
                            modifier = Modifier.testTag("brands_cart_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartQuantity > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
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
                }

                // Inline brand search
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Find a brand (e.g. Sapphire, Maria B, Khaadi)...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("brands_search_input"),
                )

                // A–Z Alphabet jump strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedLetter == null,
                            onClick = { selectedLetter = null },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("brand_letter_all"),
                        )
                    }
                    items(letters) { letter ->
                        FilterChip(
                            selected = selectedLetter == letter,
                            onClick = {
                                selectedLetter = if (selectedLetter == letter) null else letter
                            },
                            label = { Text(letter.toString()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("brand_letter_$letter"),
                        )
                    }
                }
            }
        }

        if (filteredGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                EmptyStateView(
                    title = "No Matching Brand",
                    subtitle = "No designer brand matched \"$searchQuery\". Try clearing the filter.",
                    actionLabel = "Show All Brands",
                    onAction = {
                        searchQuery = ""
                        selectedLetter = null
                    },
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = contentPadding.calculateBottomPadding() + 98.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Featured Top Designer Row when viewing full A–Z directory
                if (searchQuery.isBlank() && selectedLetter == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Top Verified Brands",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(featuredBrands, key = { "top_${it.id}" }) { brand ->
                                    BrandLogoTile(
                                        brand = brand,
                                        tileWidth = 76.dp,
                                        tileHeight = 52.dp,
                                        onClick = { onBrandClick(brand.name) },
                                        modifier = Modifier.width(81.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                filteredGroups.forEach { (letter, brandsInLetter) ->
                    item(
                        key = "header_$letter",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = letter.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = "${brandsInLetter.size} Verified ${if (brandsInLetter.size == 1) "Brand" else "Brands"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    items(brandsInLetter, key = { it.id }) { brand ->
                        BrandLogoTile(
                            brand = brand,
                            tileHeight = 66.dp,
                            fillCardWidth = true,
                            onClick = { onBrandClick(brand.name) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductListingScreen(
    collectionHandle: String,
    collectionTitle: String,
    queryFilter: String = "",
    brandName: String = "",
    viewModel: CategoryViewModel,
    wishlistHandles: Set<String>,
    cartQuantity: Int = 0,
    onBack: () -> Unit,
    onSearchClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAddToCart: ((Product) -> Unit)? = null,
) {
    val state by viewModel.listingState.collectAsStateWithLifecycle()
    val filter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val ratingSummaries by viewModel.ratingSummariesState.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(collectionHandle, collectionTitle, queryFilter, brandName) {
        viewModel.ensureListingLoaded(
            collectionHandle = collectionHandle.takeIf { it.isNotBlank() },
            collectionTitle = collectionTitle.takeIf { it.isNotBlank() },
            queryFilter = queryFilter,
            brandName = brandName,
        )
    }

    val currentData = (state as? UiState.Success)?.data
    val effectiveCollectionHandle = currentData?.collectionHandle?.takeIf { it.isNotBlank() }
        ?: collectionHandle.takeIf { it.isNotBlank() }
    val activeBrandName = brandName.ifBlank { currentData?.brandName.orEmpty() }
    val brandProfile = remember(activeBrandName) {
        activeBrandName.takeIf { it.isNotBlank() }?.let { BrandCatalog.findBrandByName(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("listing_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collectionTitle.ifBlank { currentData?.collectionTitle ?: "Collection" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val activeSub = currentData?.activeSubcategoryLabel
                        if (!activeSub.isNullOrBlank()) {
                            Text(
                                text = activeSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.testTag("listing_search_button"),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search")
                    }
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.testTag("listing_filter_button"),
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Filter products")
                    }
                    IconButton(
                        onClick = onCartClick,
                        modifier = Modifier.testTag("listing_cart_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartQuantity > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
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

                // Related Subcategories strip when available
                val subcategories = currentData?.relatedSubcategories.orEmpty()
                if (subcategories.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        item {
                            val allSelected = currentData?.activeSubcategoryLabel == null
                            FilterChip(
                                selected = allSelected,
                                onClick = { viewModel.selectSubcategory(null) },
                                label = { Text("All") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("subcategory_chip_all"),
                            )
                        }
                        items(subcategories, key = { it.id }) { sub ->
                            val isSelected = currentData?.activeSubcategoryLabel.equals(sub.title, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectSubcategory(sub) },
                                label = { Text(sub.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("subcategory_chip_${sub.id}"),
                            )
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = filter.inStockOnly,
                            onClick = {
                                viewModel.loadProductListing(
                                    collectionHandle = effectiveCollectionHandle,
                                    titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                    queryFilter = filter.query,
                                    inStockOnly = !filter.inStockOnly,
                                )
                            },
                            label = { Text("In Stock Only") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                    items(
                        listOf(
                            ProductSortOrder.NEWEST,
                            ProductSortOrder.BEST_SELLING,
                            ProductSortOrder.PRICE_LOW_TO_HIGH,
                            ProductSortOrder.PRICE_HIGH_TO_LOW,
                        )
                    ) { sortOrder ->
                        FilterChip(
                            selected = filter.sortOrder == sortOrder,
                            onClick = {
                                viewModel.loadProductListing(
                                    collectionHandle = effectiveCollectionHandle,
                                    titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                    queryFilter = filter.query,
                                    sortOrder = sortOrder,
                                )
                            },
                            label = { Text(sortOrder.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        }

        if (brandProfile != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .width(102.dp)
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        BrandLogoEmblem(
                            brand = brandProfile,
                            compact = true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = brandProfile.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified Brand",
                                tint = VerifiedTickBlue,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = if (currentData != null) {
                                "Verified Brand • ${currentData.products.size} articles"
                            } else {
                                "Official Verified Designer Brand"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        when (val ui = state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ProductGridShimmer()
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    StorefrontConfigNoticeCard(
                        message = ui.message,
                        isConfigMissing = ui.isConfigMissing,
                        onRetry = {
                            viewModel.loadProductListing(
                                collectionHandle = effectiveCollectionHandle,
                                titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                brandName = activeBrandName.takeIf { it.isNotBlank() },
                                queryFilter = queryFilter,
                                forceReload = true,
                            )
                        },
                    )
                }
            }

            is UiState.Success -> {
                val products = ui.data.products
                if (products.isEmpty()) {
                    EmptyStateView(
                        title = if (brandProfile != null) "No Articles Currently Listed" else "No Ensembles Found",
                        subtitle = if (brandProfile != null) {
                            "No ${brandProfile.name} pieces are currently listed with these filters. Browse other verified brands or clear filters."
                        } else {
                            "Try clearing filters or exploring another collection."
                        },
                        actionLabel = if (brandProfile != null) "Browse Brands" else "Show All",
                        onAction = {
                            if (brandProfile != null && (filter.inStockOnly || filter.selectedSize != null || filter.selectedColor != null || filter.minPricePkr != null || filter.maxPricePkr != null)) {
                                viewModel.loadProductListing(
                                    collectionHandle = collectionHandle.takeIf { it.isNotBlank() },
                                    titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                    brandName = activeBrandName.takeIf { it.isNotBlank() },
                                    queryFilter = "",
                                    inStockOnly = false,
                                    minPricePkr = null,
                                    maxPricePkr = null,
                                    selectedSize = null,
                                    selectedColor = null,
                                    forceReload = true,
                                    resetSubcategory = true,
                                )
                            } else if (brandProfile != null) {
                                onBack()
                            } else {
                                viewModel.loadProductListing(
                                    collectionHandle = collectionHandle.takeIf { it.isNotBlank() },
                                    titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                    brandName = null,
                                    queryFilter = "",
                                    inStockOnly = false,
                                    minPricePkr = null,
                                    maxPricePkr = null,
                                    selectedSize = null,
                                    selectedColor = null,
                                    forceReload = true,
                                    resetSubcategory = true,
                                )
                            }
                        },
                    )
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(products, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                isWishlisted = product.handle in wishlistHandles,
                                onProductClick = { onProductClick(product.handle) },
                                onToggleWishlist = { onToggleWishlist(product) },
                                onQuickAddToCart = if (product.availableForSale && onQuickAddToCart != null) {
                                    { onQuickAddToCart(product) }
                                } else null,
                                ratingSummary = ratingSummaries[product.handle],
                            )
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
                    listOf("Black", "Burgundy", "White", "Ivory", "Emerald", "Maroon").forEach { color ->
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
                            viewModel.loadProductListing(
                                collectionHandle = collectionHandle.takeIf { it.isNotBlank() },
                                titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                queryFilter = queryFilter,
                                sortOrder = ProductSortOrder.NEWEST,
                                inStockOnly = false,
                                minPricePkr = null,
                                maxPricePkr = null,
                                selectedSize = null,
                                selectedColor = null,
                                forceReload = true,
                                resetSubcategory = true,
                            )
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
                            viewModel.loadProductListing(
                                collectionHandle = effectiveCollectionHandle,
                                titleOverride = collectionTitle.takeIf { it.isNotBlank() },
                                queryFilter = filter.query,
                                sortOrder = filter.sortOrder,
                                inStockOnly = inStock,
                                minPricePkr = minPriceText.toDoubleOrNull(),
                                maxPricePkr = maxPriceText.toDoubleOrNull(),
                                selectedSize = selectedSize,
                                selectedColor = selectedColor,
                            )
                            showFilterSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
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
