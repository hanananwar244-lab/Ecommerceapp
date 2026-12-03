package com.example.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ui.theme.DawoodBlack
import com.example.ui.theme.DawoodBurgundy
import com.example.ui.theme.VerifiedTickBlue
import com.example.R
import com.example.domain.model.Product
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.PromotionalBanner
import com.example.domain.model.UiState
import com.example.presentation.components.BrandLogoTile
import com.example.presentation.components.DawoodBrandWordmark
import com.example.presentation.components.ProductCard
import com.example.presentation.components.ProductGridShimmer
import com.example.presentation.components.ShimmerBox
import com.example.presentation.components.StorefrontConfigNoticeCard
import com.example.presentation.components.ViewAllBrandsTile
import com.example.utils.BrandCatalog
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    currentUserId: String?,
    onNavigateToSearch: () -> Unit,
    onNavigateToBrands: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToTrackOrder: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProduct: (String) -> Unit,
    onNavigateToBrand: (String) -> Unit,
    onNavigateToCollection: (handle: String, title: String) -> Unit,
    onShowSnackbar: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isBackgroundRefreshing.collectAsStateWithLifecycle()
    val wishlistHandles by viewModel.wishlistHandles.collectAsStateWithLifecycle()
    val ratingSummaries by viewModel.ratingSummaries.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.ShowMessage -> onShowSnackbar(event.message)
                is HomeEvent.NavigateToProduct -> onNavigateToProduct(event.handle)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Pure White Brand Header + Search Bar + Wishlist & Bag Counter
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DawoodBrandWordmark(compact = true)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeaderCircleButton(
                            onClick = onNavigateToNotifications,
                            testTag = "home_notifications_button",
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        HeaderCircleButton(
                            onClick = onNavigateToWishlist,
                            testTag = "home_wishlist_button",
                        ) {
                            BadgedBox(
                                badge = {
                                    if (wishlistHandles.isNotEmpty()) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) {
                                            Text(wishlistHandles.size.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Wishlist",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        HeaderCircleButton(
                            onClick = onNavigateToCart,
                            testTag = "home_cart_button",
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cart.totalQuantity > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) {
                                            Text(cart.totalQuantity.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingBag,
                                    contentDescription = "Shopping Bag",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Clean Fashion App Search Bar + Track Order Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_search_bar")
                            .clickable(onClick = onNavigateToSearch),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = stringResource(R.string.action_search),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_track_order_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    ) {
                        IconButton(onClick = onNavigateToTrackOrder) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = "Track Order",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 98.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val state = uiState) {
                is UiState.Loading -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            ShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp),
                                shape = MaterialTheme.shapes.large,
                            )
                            ProductGridShimmer()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            StorefrontConfigNoticeCard(
                                message = state.message,
                                isConfigMissing = state.isConfigMissing,
                                onRetry = { viewModel.loadHome(forceRefresh = true) },
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val data = state.data
                    val showcase = data.showcase

                    // Promotional Fashion Banners Slider
                    if (showcase.banners.isNotEmpty()) {
                        item {
                            WebsitePromotionalSlider(
                                banners = showcase.banners,
                                onBannerClick = { banner ->
                                    when {
                                        !banner.targetProductHandle.isNullOrBlank() ->
                                            onNavigateToProduct(banner.targetProductHandle)
                                        !banner.targetCollectionHandle.isNullOrBlank() ->
                                            onNavigateToCollection(banner.targetCollectionHandle, banner.title)
                                        else -> onNavigateToCollection("", "All Collections")
                                    }
                                },
                            )
                        }
                    }

                    // First-line Verified Designer Brands row + View All Brands
                    item {
                        ShopByBrandsSection(
                            onViewAllBrands = onNavigateToBrands,
                            onBrandClick = { brand -> onNavigateToBrand(brand.name) },
                        )
                    }

                    // Featured Collections (horizontal highlight cards)
                    if (showcase.featuredProducts.isNotEmpty()) {
                        item {
                            ProductCarouselSection(
                                title = "Featured Collections",
                                subtitle = "",
                                products = showcase.featuredProducts,
                                wishlistHandles = wishlistHandles,
                                ratingSummaries = ratingSummaries,
                                onSeeAll = { onNavigateToCollection("", "Featured Collections") },
                                onProductClick = onNavigateToProduct,
                                onToggleWishlist = { viewModel.toggleWishlist(currentUserId, it) },
                                onQuickAdd = { viewModel.quickAddToCart(it) },
                            )
                        }
                    }

                    // New Arrivals Carousel
                    if (showcase.newArrivals.isNotEmpty()) {
                        val newCollection = showcase.collections.firstOrNull {
                            it.handle.contains("new", ignoreCase = true) ||
                                it.title.contains("new", ignoreCase = true)
                        }
                        item {
                            ProductCarouselSection(
                                title = "New Arrivals",
                                subtitle = "Latest silhouettes fresh on dawooddesigners.com",
                                products = showcase.newArrivals,
                                wishlistHandles = wishlistHandles,
                                ratingSummaries = ratingSummaries,
                                onSeeAll = {
                                    onNavigateToCollection(
                                        newCollection?.handle.orEmpty(),
                                        newCollection?.title ?: "New Arrivals",
                                    )
                                },
                                onProductClick = onNavigateToProduct,
                                onToggleWishlist = { viewModel.toggleWishlist(currentUserId, it) },
                                onQuickAdd = { viewModel.quickAddToCart(it) },
                            )
                        }
                    }

                    // Trending Now Carousel
                    if (showcase.trendingProducts.isNotEmpty()) {
                        item {
                            ProductCarouselSection(
                                title = "Trending Now",
                                subtitle = "Most loved styles & seasonal favorites",
                                products = showcase.trendingProducts,
                                wishlistHandles = wishlistHandles,
                                ratingSummaries = ratingSummaries,
                                onSeeAll = { onNavigateToCollection("", "Trending Now") },
                                onProductClick = onNavigateToProduct,
                                onToggleWishlist = { viewModel.toggleWishlist(currentUserId, it) },
                                onQuickAdd = { viewModel.quickAddToCart(it) },
                            )
                        }
                    }

                    // Best Sellers Carousel
                    if (showcase.bestSellers.isNotEmpty()) {
                        item {
                            ProductCarouselSection(
                                title = "Best Sellers",
                                subtitle = "Customer favorites across Pakistan",
                                products = showcase.bestSellers,
                                wishlistHandles = wishlistHandles,
                                ratingSummaries = ratingSummaries,
                                onSeeAll = { onNavigateToCollection("", "Best Sellers") },
                                onProductClick = onNavigateToProduct,
                                onToggleWishlist = { viewModel.toggleWishlist(currentUserId, it) },
                                onQuickAdd = { viewModel.quickAddToCart(it) },
                            )
                        }
                    }

                    // Recommended Products 2-Column Grid
                    val recommended = (showcase.saleProducts + showcase.featuredProducts + showcase.newArrivals)
                        .distinctBy { it.id }
                        .take(6)
                    if (recommended.isNotEmpty()) {
                        item {
                            RecommendedGridSection(
                                products = recommended,
                                wishlistHandles = wishlistHandles,
                                ratingSummaries = ratingSummaries,
                                onSeeAll = { onNavigateToCollection("", "Recommended Products") },
                                onProductClick = onNavigateToProduct,
                                onToggleWishlist = { viewModel.toggleWishlist(currentUserId, it) },
                                onQuickAdd = { viewModel.quickAddToCart(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
            content = content,
        )
    }
}

@Composable
private fun WebsitePromotionalSlider(
    banners: List<PromotionalBanner>,
    onBannerClick: (PromotionalBanner) -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { banners.size.coerceAtLeast(1) })

    LaunchedEffect(pagerState.currentPage, banners) {
        if (banners.size > 1) {
            val nextIdx = (pagerState.currentPage + 1) % banners.size
            val nextUrl = banners[nextIdx].imageUrl
            if (!nextUrl.isNullOrBlank()) {
                context.imageLoader.enqueue(
                    ImageRequest.Builder(context)
                        .data(nextUrl)
                        .size(960, 480)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                )
            }
        }
    }

    LaunchedEffect(banners.size, pagerState.isScrollInProgress) {
        if (banners.size > 1 && !pagerState.isScrollInProgress) {
            delay(4500L)
            val next = (pagerState.currentPage + 1) % banners.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
        ) { idx ->
            val banner = banners[idx]
            val request = remember(banner.imageUrl) {
                ImageRequest.Builder(context)
                    .data(banner.imageUrl)
                    .size(960, 480)
                    .build()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onBannerClick(banner) }
                    .testTag("home_promo_banner_$idx"),
            ) {
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = banner.title,
                    contentScale = ContentScale.Crop,
                    loading = {
                        ShimmerBox(
                            modifier = Modifier.fillMaxSize(),
                            shape = MaterialTheme.shapes.large,
                        )
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(DawoodBlack, DawoodBurgundy)
                                    )
                                )
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.06f),
                                    Color.Black.copy(alpha = 0.72f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 88.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (banner.subtitle.isNotBlank()) {
                        Text(
                            text = banner.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { onBannerClick(banner) },
                        modifier = Modifier.height(38.dp),
                        shape = RoundedCornerShape(19.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(banner.ctaLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (banners.size > 1) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(banners.size) { dotIdx ->
                                val active = pagerState.currentPage == dotIdx
                                Box(
                                    modifier = Modifier
                                        .height(5.dp)
                                        .width(if (active) 16.dp else 5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (active) Color.White
                                            else Color.White.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopByBrandsSection(
    onViewAllBrands: () -> Unit,
    onBrandClick: (com.example.utils.DesignerBrand) -> Unit,
) {
    val flagshipBrands = remember { BrandCatalog.featuredFlagshipBrands }
    val totalBrandsCount = remember { BrandCatalog.allBrands.size }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Shop by Brands",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "All brands verified",
                    tint = VerifiedTickBlue,
                    modifier = Modifier.size(17.dp),
                )
            }
            Text(
                text = "View All ($totalBrandsCount)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .testTag("home_view_all_brands")
                    .clickable(onClick = onViewAllBrands)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val horizontalMargin = 16.dp
            val itemGap = 7.dp
            val availableWidth = (maxWidth - horizontalMargin * 2 - itemGap * 3).coerceAtLeast(240.dp)
            val cardSlotWidth = (availableWidth / 4.12f).coerceIn(72.dp, 98.dp)
            val cardLogoWidth = cardSlotWidth - 5.dp

            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalMargin),
                horizontalArrangement = Arrangement.spacedBy(itemGap),
            ) {
                items(flagshipBrands, key = { it.id }) { brand ->
                    BrandLogoTile(
                        brand = brand,
                        tileWidth = cardLogoWidth,
                        tileHeight = 52.dp,
                        onClick = { onBrandClick(brand) },
                        modifier = Modifier.width(cardSlotWidth),
                    )
                }
                item(key = "view_all_brands_tile") {
                    ViewAllBrandsTile(
                        totalBrandsCount = totalBrandsCount,
                        tileWidth = cardLogoWidth,
                        tileHeight = 52.dp,
                        onClick = onViewAllBrands,
                        modifier = Modifier.width(cardSlotWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedGridSection(
    products: List<Product>,
    wishlistHandles: Set<String>,
    ratingSummaries: Map<String, ProductRatingSummary>,
    onSeeAll: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAdd: (Product) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recommended Products",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Handpicked ensembles for you",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "See All",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        val rows = products.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.handle in wishlistHandles,
                        onProductClick = { onProductClick(product.handle) },
                        onToggleWishlist = { onToggleWishlist(product) },
                        onQuickAddToCart = if (product.availableForSale) {
                            { onQuickAdd(product) }
                        } else null,
                        ratingSummary = ratingSummaries[product.handle],
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ProductCarouselSection(
    title: String,
    subtitle: String,
    products: List<Product>,
    wishlistHandles: Set<String>,
    ratingSummaries: Map<String, ProductRatingSummary>,
    onSeeAll: (() -> Unit)?,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAdd: (Product) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onSeeAll != null) {
                Text(
                    text = "See All",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSeeAll)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(products, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    isWishlisted = product.handle in wishlistHandles,
                    onProductClick = { onProductClick(product.handle) },
                    onToggleWishlist = { onToggleWishlist(product) },
                    onQuickAddToCart = if (product.availableForSale) {
                        { onQuickAdd(product) }
                    } else null,
                    ratingSummary = ratingSummaries[product.handle],
                    modifier = Modifier.width(176.dp),
                )
            }
        }
    }
}
