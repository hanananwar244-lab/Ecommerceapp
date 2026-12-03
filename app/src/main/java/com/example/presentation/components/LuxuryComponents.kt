package com.example.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.Product
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.StoreCollection
import com.example.ui.theme.BurgundySoftTint
import com.example.ui.theme.CategoryTileInnerDark
import com.example.ui.theme.CategoryTileInnerLight
import com.example.ui.theme.DawoodBlack
import com.example.ui.theme.DawoodBurgundy
import com.example.ui.theme.DawoodMotion
import com.example.ui.theme.HairlineLightBorder
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PriceCardTextStyle
import com.example.ui.theme.PriceStrikeTextStyle
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VerifiedTickBlue
import com.example.ui.theme.pressScaleEffect
import com.example.utils.BrandAndBadgeHelper
import com.example.utils.CategoryIconResolver
import com.example.utils.DesignerBrand
import com.example.utils.Formatters
import com.example.utils.ProductBadge
import com.example.utils.ProductBadgeTone
import java.util.Locale

@Composable
fun DawoodBrandWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    // Renders the exact original Dawood Designers logo crisp and readable in a clean white container
    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Image(
            painter = painterResource(id = R.drawable.dawood_official_logo),
            contentDescription = "Dawood Designers Official Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = if (compact) 2.dp else 6.dp, vertical = if (compact) 0.dp else 3.dp)
                .height(if (compact) 44.dp else 64.dp)
                .width(if (compact) 156.dp else 210.dp),
        )
    }
}

@Composable
fun VerifiedBrandBadge(
    vendor: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.labelSmall,
    uppercase: Boolean = false,
) {
    if (vendor.isBlank()) return
    val isVerified = remember(vendor) { BrandAndBadgeHelper.isVerifiedBrand(vendor) }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (uppercase) vendor.uppercase() else vendor,
            style = textStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (isVerified) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Verified brand",
                tint = VerifiedTickBlue,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
fun ProductPromoBadgePill(
    badge: ProductBadge,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, border) = when (badge.tone) {
        ProductBadgeTone.BURGUNDY -> Triple(DawoodBurgundy, Color.White, DawoodBurgundy)
        ProductBadgeTone.BLACK -> Triple(DawoodBlack, Color.White, DawoodBlack)
        ProductBadgeTone.WHITE -> Triple(Color.White.copy(alpha = 0.95f), DawoodBlack, HairlineLightBorder)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, border),
    ) {
        Text(
            text = badge.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun CompactStarRatingRow(
    summary: ProductRatingSummary?,
    modifier: Modifier = Modifier,
) {
    if (summary == null || !summary.hasReviews) return
    val formatted = remember(summary.averageRating) {
        String.format(Locale.US, "%.1f", summary.averageRating)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Rated $formatted out of 5",
            tint = RatingGold,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = "$formatted (${summary.reviewCount})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ProductPriceRow(
    priceAmount: Double,
    compareAtAmount: Double? = null,
    modifier: Modifier = Modifier,
    priceStyle: TextStyle = PriceCardTextStyle,
    strikeStyle: TextStyle = PriceStrikeTextStyle,
) {
    val hasDiscount = compareAtAmount != null && compareAtAmount > priceAmount
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = Formatters.formatPkr(priceAmount),
            style = priceStyle,
            color = if (hasDiscount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        if (hasDiscount && compareAtAmount != null) {
            Text(
                text = Formatters.formatPkr(compareAtAmount),
                style = strikeStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CategoryAtelierArtwork(
    title: String,
    modifier: Modifier = Modifier,
) {
    val initials = remember(title) {
        title.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "DD" }
    }
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White,
                        BurgundySoftTint.copy(alpha = 0.72f),
                        Color(0xFFF6F2F3),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = DawoodBurgundy.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.10f, h * 0.10f),
                size = Size(w * 0.80f, h * 0.80f),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 2.2f),
            )
            drawCircle(
                color = DawoodBurgundy.copy(alpha = 0.08f),
                radius = minOf(w, h) * 0.34f,
                center = Offset(w * 0.5f, h * 0.46f),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = initials,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = DawoodBurgundy,
            )
            Text(
                text = "ATELIER",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.6.sp,
                color = DawoodBlack.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun CategoryIconTile(
    collection: StoreCollection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileSize: Dp = 56.dp,
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val innerTileColor = if (isDarkTheme) CategoryTileInnerDark else CategoryTileInnerLight
    val iconRes = remember(collection.handle, collection.title) {
        CategoryIconResolver.resolveIconRes(collection.handle, collection.title)
    }
    val displayTitle = remember(collection.title, collection.handle) {
        collection.title.ifBlank { collection.handle.replace('-', ' ') }
    }
    val outerShape = RoundedCornerShape(16.dp)
    val innerShape = RoundedCornerShape(13.dp)

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("category_card_${collection.handle}")
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Surface(
            modifier = Modifier.size(tileSize),
            shape = outerShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 0.5.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(innerShape)
                    .background(innerTileColor),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = displayTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                )
            }
        }

        Text(
            text = displayTitle,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("category_title_${collection.handle}"),
        )
    }
}

@Composable
fun BrandLogoEmblem(
    brand: DesignerBrand,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    val context = LocalContext.current
    val innerShape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
    var useFallback by remember(brand.id) { mutableStateOf(false) }
    var imageFailed by remember(brand.id) { mutableStateOf(false) }
    val activeLogoUrl = remember(brand.id, useFallback) {
        if (!useFallback) brand.logoImageUrl else brand.fallbackLogoUrl
    }

    Box(
        modifier = modifier
            .clip(innerShape)
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        when {
            brand.logoDrawableRes != null -> {
                Image(
                    painter = painterResource(id = brand.logoDrawableRes),
                    contentDescription = "${brand.name} official logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compact) 3.dp else 5.dp, vertical = if (compact) 2.dp else 4.dp),
                )
            }

            !imageFailed && !activeLogoUrl.isNullOrBlank() -> {
                val request = remember(activeLogoUrl, compact) {
                    ImageRequest.Builder(context)
                        .data(activeLogoUrl)
                        .bitmapConfig(android.graphics.Bitmap.Config.ARGB_8888)
                        .allowRgb565(false)
                        .size(if (compact) 320 else 440, if (compact) 200 else 260)
                        .build()
                }
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = "${brand.name} official logo",
                    contentScale = ContentScale.Fit,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                    loading = {
                        ShimmerBox(modifier = Modifier.fillMaxSize(), shape = innerShape)
                    },
                    error = {
                        androidx.compose.runtime.LaunchedEffect(activeLogoUrl) {
                            if (!useFallback && !brand.fallbackLogoUrl.isNullOrBlank()) {
                                useFallback = true
                            } else {
                                imageFailed = true
                            }
                        }
                        BrandWordmarkPlaceholder(brand = brand, compact = compact)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compact) 4.dp else 7.dp, vertical = if (compact) 3.dp else 5.dp),
                )
            }

            else -> {
                BrandWordmarkPlaceholder(brand = brand, compact = compact)
            }
        }
    }
}

@Composable
private fun BrandWordmarkPlaceholder(
    brand: DesignerBrand,
    compact: Boolean,
) {
    val displayLabel = remember(brand.name) {
        brand.name.removeSuffix("*").trim()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF8F7))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = displayLabel,
            fontFamily = if (brand.isSerif) PlayfairDisplayFontFamily else FontFamily.SansSerif,
            fontWeight = FontWeight.ExtraBold,
            fontSize = when {
                compact && displayLabel.length <= 8 -> 12.5.sp
                compact && displayLabel.length <= 13 -> 11.sp
                compact -> 10.sp
                displayLabel.length <= 11 -> 15.sp
                else -> 12.5.sp
            },
            lineHeight = if (compact) 13.5.sp else 16.5.sp,
            letterSpacing = 0.25.sp,
            color = DawoodBlack,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (compact) 22.dp else 28.dp)
                .height(2.dp)
                .background(DawoodBurgundy.copy(alpha = 0.85f))
        )
    }
}

@Composable
fun BrandLogoTile(
    brand: DesignerBrand,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileWidth: Dp = 76.dp,
    tileHeight: Dp = 50.dp,
    fillCardWidth: Boolean = false,
) {
    val compact = tileHeight < 60.dp
    val outerShape = RoundedCornerShape(13.dp)

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(13.dp))
            .testTag("brand_card_${brand.id}")
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = if (fillCardWidth) {
                Modifier
                    .fillMaxWidth()
                    .height(tileHeight + 5.dp)
            } else {
                Modifier
                    .width(tileWidth + 5.dp)
                    .height(tileHeight + 5.dp)
            },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = if (fillCardWidth) {
                    Modifier
                        .fillMaxWidth()
                        .height(tileHeight)
                        .padding(horizontal = 2.dp)
                } else {
                    Modifier.size(width = tileWidth, height = tileHeight)
                },
                shape = outerShape,
                color = Color.White,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp,
            ) {
                BrandLogoEmblem(
                    brand = brand,
                    compact = compact,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (brand.verified) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(if (compact) 16.dp else 19.dp),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "${brand.name} verified brand",
                        tint = VerifiedTickBlue,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(1.dp),
                    )
                }
            }
        }

        Text(
            text = brand.name,
            style = MaterialTheme.typography.labelMedium,
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            lineHeight = if (compact) 13.5.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("brand_title_${brand.id}"),
        )
    }
}

@Composable
fun ViewAllBrandsTile(
    totalBrandsCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileWidth: Dp = 76.dp,
    tileHeight: Dp = 50.dp,
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(13.dp))
            .testTag("view_all_brands_tile")
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(tileWidth + 5.dp)
                .height(tileHeight + 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(width = tileWidth, height = tileHeight),
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "A–Z",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "$totalBrandsCount+",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        Text(
            text = "View All",
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.5.sp,
            lineHeight = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    elevation: Dp = 1.5.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    val borderColor = MaterialTheme.colorScheme.outline
    Surface(
        modifier = modifier,
        shape = shape,
        color = surfaceColor,
        shadowElevation = elevation,
        border = BorderStroke(0.8.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translateAnim - 280f, 0f),
        end = Offset(translateAnim, 240f),
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush),
    )
}

@Composable
fun SmoothStoreImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    contentScale: ContentScale = ContentScale.Crop,
    fallbackTitle: String = "DD",
) {
    if (model == null || (model is String && model.isBlank())) {
        CategoryAtelierArtwork(
            title = fallbackTitle,
            modifier = modifier.clip(shape),
        )
        return
    }
    SubcomposeAsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        loading = {
            ShimmerBox(modifier = Modifier.fillMaxSize(), shape = shape)
        },
        error = {
            CategoryAtelierArtwork(
                title = fallbackTitle,
                modifier = Modifier.fillMaxSize(),
            )
        },
        modifier = modifier.clip(shape),
    )
}

@Composable
fun ProductGridShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.76f),
                            shape = MaterialTheme.shapes.medium,
                        )
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(15.dp),
                        )
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    isWishlisted: Boolean,
    onProductClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onQuickAddToCart: (() -> Unit)?,
    modifier: Modifier = Modifier,
    ratingSummary: ProductRatingSummary? = null,
) {
    val context = LocalContext.current
    val imageRequest = remember(product.primaryImageUrl) {
        ImageRequest.Builder(context)
            .data(product.primaryImageUrl)
            .size(440, 560)
            .build()
    }
    val badges = remember(product.id, product.tags, product.collections, product.discountPercent) {
        BrandAndBadgeHelper.deriveProductBadges(product)
    }
    val heartScale by animateFloatAsState(
        targetValue = if (isWishlisted) 1.16f else 1f,
        animationSpec = DawoodMotion.subtleBounce(),
        label = "wishlist_heart_scale",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect()
            .testTag("product_card_${product.handle}")
            .clickable(onClick = onProductClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                SmoothStoreImage(
                    model = imageRequest,
                    contentDescription = product.title,
                    contentScale = ContentScale.Crop,
                    fallbackTitle = product.title,
                    modifier = Modifier.fillMaxSize(),
                )

                // Clean Collection / Promo Pill only (zero Sold Out image badges)
                if (badges.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        ProductPromoBadgePill(badge = badges.first())
                    }
                }

                // Floating Circular Wishlist Button with 48dp accessible touch target
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .minimumInteractiveComponentSize(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                ) {
                    IconButton(
                        onClick = onToggleWishlist,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("wishlist_btn_${product.handle}"),
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                            tint = if (isWishlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(19.dp)
                                .graphicsLayer {
                                    scaleX = heartScale
                                    scaleY = heartScale
                                },
                        )
                    }
                }

                // Floating Quick Add-to-Bag Button
                if (product.availableForSale && onQuickAddToCart != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .minimumInteractiveComponentSize(),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shadowElevation = 3.dp,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        IconButton(
                            onClick = onQuickAddToCart,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("quick_add_${product.handle}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = "Quick add ${product.title} to bag",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                VerifiedBrandBadge(
                    vendor = product.vendor,
                    textStyle = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val displayRating = remember(product.handle, ratingSummary) {
                    BrandAndBadgeHelper.resolveDisplayRatingSummary(product.handle, ratingSummary)
                }
                CompactStarRatingRow(summary = displayRating)
                ProductPriceRow(
                    priceAmount = product.price.amount,
                    compareAtAmount = product.compareAtPrice?.amount,
                )
            }
        }
    }
}

@Composable
fun StorefrontConfigNoticeCard(
    message: String,
    isConfigMissing: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.SettingsEthernet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isConfigMissing) stringResource(R.string.store_connection_missing_title) else "Unable to Load Storefront",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isConfigMissing) stringResource(R.string.store_connection_missing_body) else message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("retry_storefront_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_action_button"),
            ) {
                Text(actionLabel)
            }
        }
    }
}
