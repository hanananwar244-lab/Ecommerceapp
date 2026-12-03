package com.example.presentation.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.CartLine
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.SmoothStoreImage
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.PriceCardTextStyle
import com.example.utils.Formatters

@Composable
fun CartScreen(
    viewModel: CartViewModel,
    isTopLevelTab: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onOpenWishlist: () -> Unit,
    onProceedToCheckout: () -> Unit,
    onNavigateToProduct: (String) -> Unit,
    onShowSnackbar: (String) -> Unit,
) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val isUpdating by viewModel.isUpdating.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.messages.collect { onShowSnackbar(it) }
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (!isTopLevelTab) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(44.dp).testTag("cart_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(44.dp))
                    }
                    Text(
                        text = "Shopping Bag",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.size(44.dp))
                }

                // Segmented Pill: My Bag | Saved Wishlist
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 1.dp,
                        ) {
                            Text(
                                text = "My Bag (${cart.totalQuantity})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenWishlist),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "Saved Wishlist",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }

                if (isUpdating) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        if (cart.lines.isEmpty()) {
            EmptyStateView(
                title = "Your Shopping Bag is Empty",
                subtitle = "Add Dawood Designers stitched, unstitched, or luxury pieces to proceed with Cash on Delivery.",
                actionLabel = stringResource(R.string.action_continue_shopping),
                onAction = onContinueShopping,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(cart.lines, key = { it.id }) { line ->
                    CartLineCard(
                        line = line,
                        enabled = !isUpdating,
                        onOpenProduct = { onNavigateToProduct(line.productHandle) },
                        onIncrement = { viewModel.updateQuantity(line.id, line.quantity + 1) },
                        onDecrement = { viewModel.updateQuantity(line.id, line.quantity - 1) },
                        onRemove = { viewModel.removeLine(line.id) },
                    )
                }
            }

            // Bottom Order Summary & Proceed to Checkout
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isTopLevelTab) {
                                Modifier.padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 14.dp,
                                    bottom = contentPadding.calculateBottomPadding() + 90.dp,
                                )
                            } else {
                                Modifier
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryRow("Product Subtotal", Formatters.formatPkr(cart.subtotal.amount))
                    val discountAmt = cart.discountAmount?.amount ?: 0.0
                    if (discountAmt > 0.01) {
                        val codeSuffix = if (cart.discountCodes.isNotEmpty()) {
                            " (${cart.discountCodes.joinToString(", ")})"
                        } else ""
                        SummaryRow(
                            label = "Discount$codeSuffix",
                            value = "- ${Formatters.formatPkr(discountAmt)}",
                            valueColor = MaterialTheme.colorScheme.secondary,
                        )
                    } else if (cart.discountCodes.isNotEmpty()) {
                        SummaryRow(
                            label = "Promo Code",
                            value = cart.discountCodes.joinToString(", "),
                            valueColor = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    SummaryRow(
                        label = "Delivery Charges",
                        value = Formatters.formatPkr(
                            cart.estimatedShipping?.amount ?: com.example.utils.ShopifyConfig.STANDARD_DELIVERY_FEE_PKR
                        ),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Total Payable",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = Formatters.formatPkr(cart.total.amount),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = ManropeFontFamily),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onProceedToCheckout,
                        enabled = !isUpdating,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("cart_checkout_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.action_proceed_checkout),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineCard(
    line: CartLine,
    enabled: Boolean,
    onOpenProduct: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val req = remember(line.imageUrl) {
        ImageRequest.Builder(context)
            .data(line.imageUrl)
            .size(220, 260)
            .build()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProduct),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmoothStoreImage(
                model = req,
                contentDescription = line.title,
                contentScale = ContentScale.Crop,
                shape = MaterialTheme.shapes.small,
                fallbackTitle = line.title,
                modifier = Modifier.size(88.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = line.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onRemove,
                        enabled = enabled,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove item",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (line.variantTitle != "Default Title") {
                    Text(
                        text = line.selectedOptions.joinToString(" • ") { "${it.name}: ${it.value}" }
                            .ifBlank { line.variantTitle },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = "Price per 1: ${Formatters.formatPkr(line.price.amount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecrement,
                                enabled = enabled,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = line.quantity.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            IconButton(
                                onClick = onIncrement,
                                enabled = enabled,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase quantity", modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Text(
                        text = Formatters.formatPkr(line.lineTotal.amount),
                        style = PriceCardTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}
