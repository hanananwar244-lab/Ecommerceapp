package com.example.presentation.product

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PublishedWithChanges
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.domain.model.UiState
import com.example.presentation.components.GlassCard
import com.example.presentation.components.ProductCard
import com.example.presentation.components.ProductPromoBadgePill
import com.example.presentation.components.ShimmerBox
import com.example.presentation.components.SmoothStoreImage
import com.example.presentation.components.StorefrontConfigNoticeCard
import com.example.presentation.components.VerifiedBrandBadge
import com.example.ui.theme.BurgundySoftTint
import com.example.ui.theme.DawoodBlack
import com.example.ui.theme.DawoodBurgundy
import com.example.ui.theme.DawoodMotion
import com.example.ui.theme.InStockEmerald
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.PriceLargeTextStyle
import com.example.ui.theme.PriceStrikeTextStyle
import com.example.ui.theme.RatingGold
import com.example.utils.BrandAndBadgeHelper
import com.example.utils.Formatters
import com.example.utils.HtmlDescriptionParser
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailsScreen(
    productHandle: String,
    viewModel: ProductDetailsViewModel,
    currentUserId: String?,
    wishlistHandles: Set<String>,
    onBack: () -> Unit,
    onNavigateToProduct: (String) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToCheckout: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onShowSnackbar: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val ratingSummary by viewModel.ratingSummary.collectAsStateWithLifecycle()
    val relatedProducts by viewModel.relatedProducts.collectAsStateWithLifecycle()
    val relatedRatingSummaries by viewModel.relatedRatingSummaries.collectAsStateWithLifecycle()
    val isSubmittingReview by viewModel.isSubmittingReview.collectAsStateWithLifecycle()
    var showZoomGallery by remember { mutableStateOf(false) }
    var expandDescription by remember { mutableStateOf(false) }

    LaunchedEffect(productHandle) {
        viewModel.loadProduct(productHandle)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProductDetailsEvent.ShowMessage -> onShowSnackbar(event.message)
                ProductDetailsEvent.AddedAndNavigateToCart -> onNavigateToCart()
                ProductDetailsEvent.AddedAndNavigateToCheckout -> onNavigateToCheckout()
            }
        }
    }

    when (val state = uiState) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp),
                    shape = MaterialTheme.shapes.large,
                )
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(26.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(22.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(110.dp))
            }
        }

        is UiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(16.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.height(16.dp))
                StorefrontConfigNoticeCard(
                    message = state.message,
                    isConfigMissing = state.isConfigMissing,
                    onRetry = { viewModel.loadProduct(productHandle) },
                )
            }
        }

        is UiState.Success -> {
            val data = state.data
            val product = data.product
            val variant = data.selectedVariant
            val activePrice = variant?.price ?: product.price
            val activeCompareAt = variant?.compareAtPrice ?: product.compareAtPrice
            val isWishlisted = product.handle in wishlistHandles
            val isAvailable = product.availableForSale && (variant?.availableForSale == true)
            val badges = remember(product.id, product.tags, product.collections, product.discountPercent) {
                BrandAndBadgeHelper.deriveProductBadges(product)
            }

            val galleryImages = remember(product) {
                product.images.map { it.url }.ifEmpty {
                    listOfNotNull(product.primaryImageUrl)
                }
            }
            val pagerState = rememberPagerState(pageCount = { galleryImages.size.coerceAtLeast(1) })

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(bottom = 116.dp),
                ) {
                    // Product Image Gallery + Minimal Overlay Controls (ONLY Back, Wishlist, Share)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(428.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        if (galleryImages.isNotEmpty()) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 0,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { showZoomGallery = true },
                            ) { idx ->
                                val req = remember(galleryImages[idx]) {
                                    ImageRequest.Builder(context)
                                        .data(galleryImages[idx])
                                        .size(900, 1100)
                                        .build()
                                }
                                SmoothStoreImage(
                                    model = req,
                                    contentDescription = "${product.title} photo ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    fallbackTitle = product.title,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        // Minimal Floating Header: Back (Left) + Wishlist & Share (Right)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                shadowElevation = 2.dp,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("product_back_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    IconButton(
                                        onClick = { viewModel.toggleWishlist(currentUserId) },
                                        modifier = Modifier.testTag("product_wishlist_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Wishlist",
                                            tint = if (isWishlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    IconButton(
                                        onClick = {
                                            val shareUrl = "${ShopifyConfig.STORE_URL}/products/${product.handle}"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "${product.title} — ${Formatters.formatPkr(activePrice.amount)}\n$shareUrl",
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share ${product.title}"))
                                        },
                                        modifier = Modifier.testTag("product_share_button"),
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share product")
                                    }
                                }
                            }
                        }

                        if (badges.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp),
                            ) {
                                ProductPromoBadgePill(badge = badges.first())
                            }
                        }
                    }

                    // Horizontal Thumbnail Strip
                    if (galleryImages.size > 1) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(galleryImages) { idx, url ->
                                val selected = pagerState.currentPage == idx
                                val thumbReq = remember(url) {
                                    ImageRequest.Builder(context)
                                        .data(url)
                                        .size(160, 160)
                                        .build()
                                }
                                SmoothStoreImage(
                                    model = thumbReq,
                                    contentDescription = "Preview photo ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    shape = CircleShape,
                                    fallbackTitle = product.title,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        },
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Brand + Verified Tick + Product Title + Genuine Rating Pill (Zero SKUs)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            VerifiedBrandBadge(
                                vendor = product.vendor,
                                textStyle = MaterialTheme.typography.labelLarge,
                                uppercase = true,
                            )
                            Text(
                                text = product.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .testTag("product_rating_stars_row")
                                    .clickable {
                                        scope.launch {
                                            scrollState.animateScrollTo(scrollState.maxValue / 2)
                                        }
                                    },
                            ) {
                                val filledStars = ratingSummary.averageRating.roundToInt().coerceIn(0, 5)
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(5) { starIndex ->
                                        val isFilled = ratingSummary.hasReviews && starIndex < filledStars
                                        Icon(
                                            imageVector = if (isFilled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = if (isFilled) RatingGold else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                if (ratingSummary.hasReviews) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", ratingSummary.averageRating)} / 5.0",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "(${ratingSummary.reviewCount} reviews)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        text = "Review Now",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        // Price Row + Bold Manrope Rs. Styling + Discount
                        val hasDiscount = activeCompareAt != null && activeCompareAt.amount > activePrice.amount
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = Formatters.formatPkr(activePrice.amount),
                                    style = PriceLargeTextStyle,
                                    color = if (hasDiscount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (hasDiscount && activeCompareAt != null) {
                                    val pct = (((activeCompareAt.amount - activePrice.amount) / activeCompareAt.amount) * 100).toInt()
                                    if (pct > 0) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                text = "$pct% OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (hasDiscount && activeCompareAt != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Original price:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = Formatters.formatPkr(activeCompareAt.amount),
                                        style = PriceStrikeTextStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = TextDecoration.LineThrough,
                                    )
                                }
                            }
                        }

                        // Website-style Live Countdown Timer Banner (Offer / Express Dispatch Cutoff)
                        if (isAvailable) {
                            ProductCountdownTimerBanner(hasDiscount = hasDiscount)
                        }

                        // Tasteful Stock Availability Pill (No Sold Out clutter)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isAvailable) InStockEmerald.copy(alpha = 0.10f)
                            else MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = if (isAvailable) "In Stock • Cash on Delivery across Pakistan"
                                else "Currently out of stock",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isAvailable) InStockEmerald else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }

                        // Variant Option Selectors (Size, Color, etc.)
                        val realOptions = product.options.filter {
                            !(it.name == "Title" && it.values == listOf("Default Title"))
                        }
                        realOptions.forEach { option ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${option.name}: ${data.selectedOptions[option.name].orEmpty()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    option.values.forEach { value ->
                                        val isSelected = data.selectedOptions[option.name] == value
                                        val optionAvailable = product.variants.any { v ->
                                            v.availableForSale && v.selectedOptions.any {
                                                it.name == option.name && it.value == value
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .clickable(enabled = optionAvailable) {
                                                    viewModel.selectOption(option.name, value)
                                                },
                                            shape = RoundedCornerShape(22.dp),
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                !optionAvailable -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline,
                                            ),
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    !optionAvailable -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                textDecoration = if (!optionAvailable) TextDecoration.LineThrough else TextDecoration.None,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Site-Accurate Structured Product Description
                        val formattedDescription = remember(product.descriptionHtml, product.description) {
                            HtmlDescriptionParser.toAnnotatedString(
                                html = product.descriptionHtml,
                                plainFallback = product.description,
                            )
                        }
                        if (formattedDescription.text.isNotBlank()) {
                            val needsReadMore = remember(formattedDescription) {
                                formattedDescription.text.length > 320 ||
                                    formattedDescription.text.count { it == '\n' } >= 8
                            }
                            Column(
                                modifier = Modifier
                                    .animateContentSize(animationSpec = DawoodMotion.expandTween())
                                    .testTag("product_description_section"),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = formattedDescription,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (expandDescription) Int.MAX_VALUE else 10,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (needsReadMore) {
                                    TextButton(
                                        onClick = { expandDescription = !expandDescription },
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        Text(
                                            text = if (expandDescription) "Show less" else "Read more",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        // Specifications & Shipping Policy (without internal codes or SKU)
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            if (product.productType.isNotBlank()) {
                                SpecificationLine("Category", product.productType)
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                            SpecificationLine("Brand", product.vendor.ifBlank { "Dawood Designers" })
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column {
                                    Text("Pakistan COD Delivery", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Standard dispatch in 2–5 working days nationwide.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.PublishedWithChanges,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column {
                                    Text("7-Day Exchange Policy", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Unused garments with original tags can be exchanged within 7 days.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Customer Reviews & Ratings
                        ProductReviewsSection(
                            productHandle = product.handle,
                            productTitle = product.title,
                            productType = product.productType,
                            summary = ratingSummary,
                            reviews = reviews,
                            currentUserId = currentUserId,
                            isSubmittingReview = isSubmittingReview,
                            onSubmitReview = { rating, comment, photoUrls, fabricAspects, onDone ->
                                viewModel.submitReview(rating, comment, photoUrls, fabricAspects, onDone)
                            },
                            onDeleteReview = { reviewId ->
                                viewModel.deleteReview(reviewId)
                            },
                            onPromptSignIn = onNavigateToSignIn,
                        )
                    }

                    // Related Products Horizontal Carousel
                    if (relatedProducts.isNotEmpty()) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Related Ensembles",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(relatedProducts, key = { it.id }) { related ->
                                    ProductCard(
                                        product = related,
                                        isWishlisted = related.handle in wishlistHandles,
                                        onProductClick = { onNavigateToProduct(related.handle) },
                                        onToggleWishlist = { viewModel.toggleWishlistForProduct(currentUserId, related) },
                                        onQuickAddToCart = null,
                                        modifier = Modifier.width(166.dp),
                                        ratingSummary = relatedRatingSummaries[related.handle],
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Bar: Quantity Pill + Add to Bag + Buy Now
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                    shadowElevation = 8.dp,
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.updateQuantity(-1) },
                                    enabled = data.quantity > 1 && isAvailable,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = data.quantity.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                                IconButton(
                                    onClick = { viewModel.updateQuantity(1) },
                                    enabled = isAvailable,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.addToCart(buyNow = false) },
                            enabled = isAvailable && !data.isAddingToCart,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("product_add_to_cart_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            if (data.isAddingToCart) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Add to Bag", maxLines = 1)
                            }
                        }

                        Button(
                            onClick = { viewModel.addToCart(buyNow = true) },
                            enabled = isAvailable && !data.isAddingToCart,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("product_buy_now_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(if (isAvailable) "Buy Now" else "Unavailable", maxLines = 1)
                        }
                    }
                }
            }

            if (showZoomGallery && galleryImages.isNotEmpty()) {
                ZoomableGalleryDialog(
                    images = galleryImages,
                    initialIndex = pagerState.currentPage,
                    onDismiss = { showZoomGallery = false },
                )
            }
        }
    }
}

@Composable
private fun SpecificationLine(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ZoomableGalleryDialog(
    images: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { images.size })
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxSize(),
            ) { idx ->
                var scale by remember { mutableFloatStateOf(1f) }
                var offsetX by remember { mutableFloatStateOf(0f) }
                var offsetY by remember { mutableFloatStateOf(0f) }

                val req = remember(images[idx]) {
                    ImageRequest.Builder(context)
                        .data(images[idx])
                        .size(1080, 1400)
                        .build()
                }
                SubcomposeAsyncImage(
                    model = req,
                    contentDescription = "Zoomed product view",
                    contentScale = ContentScale.Fit,
                    loading = { CircularProgressIndicator(color = Color.White) },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 3.5f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY,
                        ),
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Close zoom", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ProductCountdownTimerBanner(
    hasDiscount: Boolean,
) {
    var remainingSeconds by remember { mutableLongStateOf(remainingSecondsUntilKarachiMidnight()) }

    LaunchedEffect(Unit) {
        while (true) {
            remainingSeconds = remainingSecondsUntilKarachiMidnight()
            delay(1000L)
        }
    }

    val hours = (remainingSeconds / 3600L).toInt().coerceIn(0, 23)
    val minutes = ((remainingSeconds % 3600L) / 60L).toInt().coerceIn(0, 59)
    val seconds = (remainingSeconds % 60L).toInt().coerceIn(0, 59)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_countdown_timer"),
        shape = RoundedCornerShape(14.dp),
        color = if (hasDiscount) BurgundySoftTint else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 0.9.dp,
            color = if (hasDiscount) DawoodBurgundy.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = DawoodBurgundy.copy(alpha = 0.12f),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = DawoodBurgundy,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (hasDiscount) "LIMITED OFFER ENDS IN" else "EXPRESS DISPATCH IN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DawoodBurgundy,
                        letterSpacing = 0.6.sp,
                    )
                    Text(
                        text = if (hasDiscount) "Order today for special price" else "Order before midnight PKT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CountdownDigitBox(value = hours, unit = "HRS", highlight = hasDiscount)
                Text(
                    text = ":",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = ManropeFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = DawoodBurgundy,
                )
                CountdownDigitBox(value = minutes, unit = "MIN", highlight = hasDiscount)
                Text(
                    text = ":",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = ManropeFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = DawoodBurgundy,
                )
                CountdownDigitBox(value = seconds, unit = "SEC", highlight = hasDiscount)
            }
        }
    }
}

@Composable
private fun CountdownDigitBox(
    value: Int,
    unit: String,
    highlight: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlight) DawoodBurgundy else DawoodBlack,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = String.format(Locale.US, "%02d", value),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ManropeFontFamily),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

private fun remainingSecondsUntilKarachiMidnight(): Long {
    val pktZone = TimeZone.getTimeZone("Asia/Karachi")
    val now = Calendar.getInstance(pktZone)
    val midnight = Calendar.getInstance(pktZone).apply {
        timeInMillis = now.timeInMillis
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ((midnight.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
}
