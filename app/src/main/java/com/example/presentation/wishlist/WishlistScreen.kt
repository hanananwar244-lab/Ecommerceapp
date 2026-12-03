package com.example.presentation.wishlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.UiState
import com.example.domain.model.WishlistProduct
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.ProductGridShimmer
import com.example.presentation.components.ProductPriceRow
import com.example.presentation.components.SmoothStoreImage

@Composable
fun WishlistScreen(
    viewModel: WishlistViewModel,
    isSignedIn: Boolean,
    cartQuantity: Int,
    onNavigateToProduct: (String) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val state by viewModel.wishlistState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { onShowSnackbar(it) }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wishlist", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (isSignedIn) "Synced with your Dawood Designers account"
                        else "Saved locally on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isSignedIn) {
                        TextButton(onClick = onNavigateToSignIn) {
                            Text("Sync", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    IconButton(
                        onClick = onNavigateToCart,
                        modifier = Modifier.testTag("wishlist_cart_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartQuantity > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.secondary) {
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
        }

        when (val ui = state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ProductGridShimmer()
                }
            }

            is UiState.Error -> {
                EmptyStateView(
                    title = "Wishlist Unavailable",
                    subtitle = ui.message,
                )
            }

            is UiState.Success -> {
                if (ui.data.isEmpty()) {
                    EmptyStateView(
                        title = "Your Wishlist is Empty",
                        subtitle = "Tap the heart on any ensemble to curate your personal wardrobe.",
                        actionLabel = "Explore Collection",
                        onAction = onNavigateToHome,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = contentPadding.calculateBottomPadding() + 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(ui.data, key = { it.productId }) { item ->
                            WishlistItemCard(
                                item = item,
                                onOpenProduct = { onNavigateToProduct(item.productHandle) },
                                onMoveToBag = {
                                    viewModel.moveToCart(item) { handle ->
                                        onNavigateToProduct(handle)
                                    }
                                },
                                onRemove = { viewModel.remove(item.productId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WishlistItemCard(
    item: WishlistProduct,
    onOpenProduct: () -> Unit,
    onMoveToBag: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProduct)
            .testTag("wishlist_card_${item.productHandle}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmoothStoreImage(
                model = item.imageUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                shape = MaterialTheme.shapes.small,
                fallbackTitle = item.title,
                modifier = Modifier.size(96.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ProductPriceRow(
                    priceAmount = item.pricePkr,
                    compareAtAmount = item.compareAtPricePkr,
                )
                Text(
                    text = if (item.availableForSale) "In Stock" else "Currently unavailable",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.availableForSale) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onMoveToBag,
                        enabled = item.availableForSale,
                        modifier = Modifier.height(40.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    ) {
                        Icon(Icons.Outlined.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (item.availableForSale) "Move to Bag" else "Unavailable", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove from wishlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
