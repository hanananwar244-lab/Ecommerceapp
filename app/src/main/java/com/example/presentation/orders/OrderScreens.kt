package com.example.presentation.orders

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CustomerOrder
import com.example.domain.model.UiState
import com.example.domain.repository.OrderRepository
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.GlassCard
import com.example.presentation.components.ProductGridShimmer
import com.example.presentation.profile.ProfileViewModel
import com.example.utils.CustomTabsLauncher
import com.example.utils.Formatters
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TrackOrderHubScreen(
    currentUserId: String?,
    orderRepository: OrderRepository,
    onBack: () -> Unit,
    onStartShopping: () -> Unit,
    onSignIn: () -> Unit,
) {
    val context = LocalContext.current
    val orders by produceState<List<CustomerOrder>>(initialValue = emptyList(), currentUserId) {
        orderRepository.observeTrackableOrders(currentUserId).collectLatest { value = it }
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
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("track_hub_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Track Order", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Live Dawood Designers orders & courier updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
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
                                    imageVector = Icons.Outlined.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dawood Designers Order Portal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "View live dispatch, courier tracking, and Cash on Delivery updates directly on dawooddesigners.com.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            CustomTabsLauncher.openCheckoutUrl(
                                context = context,
                                url = "${ShopifyConfig.STORE_URL}/account",
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_order_portal_button"),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Check Live Order Status")
                    }
                }
            }

            item {
                Text(
                    text = if (orders.isEmpty()) "Recent Placed Orders" else "Your Placed Orders (${orders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (orders.isEmpty()) {
                item {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = "No orders recorded on this device yet.",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Orders you place via Cash on Delivery checkout appear right here for instant tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onStartShopping,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(23.dp),
                            ) {
                                Text("Shop Now")
                            }
                            if (currentUserId == null) {
                                OutlinedButton(
                                    onClick = onSignIn,
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(23.dp),
                                ) {
                                    Text("Sign In")
                                }
                            }
                        }
                    }
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    TrackableOrderTimelineCard(
                        order = order,
                        onOpenTracking = {
                            val target = order.trackingUrl?.takeIf { it.isNotBlank() }
                                ?: order.checkoutUrl?.takeIf { it.isNotBlank() }
                                ?: "${ShopifyConfig.STORE_URL}/account"
                            CustomTabsLauncher.openCheckoutUrl(context, target)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackableOrderTimelineCard(
    order: CustomerOrder,
    onOpenTracking: () -> Unit,
) {
    val status = order.fulfillmentStatus.uppercase()
    val steps = listOf(
        "Order Placed" to true,
        "Order Confirmed" to (status != "CHECKOUT_OPENED"),
        "Dispatched" to (status == "FULFILLED" || status == "IN_TRANSIT" || status == "DELIVERED"),
        "Delivered (COD)" to (status == "DELIVERED"),
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trackable_order_${order.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(order.orderNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = order.fulfillmentStatus.replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "${order.itemsSummary} • ${Formatters.formatPkr(order.totalPkr)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = Formatters.formatDate(order.createdAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            steps.forEach { (label, completed) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (completed) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenTracking,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(22.dp),
            ) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    if (!order.trackingNumber.isNullOrBlank()) "Track #${order.trackingNumber}"
                    else "Open Order Details"
                )
            }
        }
    }
}

@Composable
fun MyOrdersScreen(
    profileViewModel: ProfileViewModel,
    onBack: () -> Unit,
    onOrderClick: (String) -> Unit,
    onStartShopping: () -> Unit,
) {
    val ordersState by profileViewModel.ordersState.collectAsStateWithLifecycle()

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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("orders_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("My Orders", style = MaterialTheme.typography.titleLarge)
            }
        }

        when (val state = ordersState) {
            is UiState.Loading -> Box(modifier = Modifier.padding(16.dp)) { ProductGridShimmer() }
            is UiState.Error -> EmptyStateView(title = "Unable to Load Orders", subtitle = state.message)
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyStateView(
                        title = "No Orders Yet",
                        subtitle = "Orders placed via Cash on Delivery checkout will appear here.",
                        actionLabel = "Shop Collections",
                        onAction = onStartShopping,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.data, key = { it.id }) { order ->
                            OrderSummaryCard(order = order, onClick = { onOrderClick(order.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(order: CustomerOrder, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = order.fulfillmentStatus.replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = Formatters.formatDate(order.createdAtMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(order.paymentMethod, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Formatters.formatPkr(order.totalPkr), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OrderDetailsScreen(
    orderId: String,
    profileViewModel: ProfileViewModel,
    onBack: () -> Unit,
    onTrackOrder: (String) -> Unit,
) {
    val context = LocalContext.current
    val ordersState by profileViewModel.ordersState.collectAsStateWithLifecycle()
    val order = (ordersState as? UiState.Success)?.data?.firstOrNull { it.id == orderId }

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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Order Details", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (order == null) {
            EmptyStateView(title = "Order Not Found", subtitle = "We could not locate this order record.")
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    Text(order.orderNumber, style = MaterialTheme.typography.headlineSmall)
                    Text(Formatters.formatDate(order.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Items (${order.itemCount}): ${order.itemsSummary}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Shipping Address: ${order.shippingAddressSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text("Payment Method: ${order.paymentMethod}", style = MaterialTheme.typography.bodyMedium)
                    Text("Payment Status: ${order.financialStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Fulfillment: ${order.fulfillmentStatus}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Order Total: ${Formatters.formatPkr(order.totalPkr)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = { onTrackOrder(order.id) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Outlined.LocalShipping, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("View Order Tracking")
                }

                if (!order.checkoutUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { CustomTabsLauncher.openCheckoutUrl(context, order.checkoutUrl) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Open Order Status Page")
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingScreen(
    orderId: String,
    profileViewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ordersState by profileViewModel.ordersState.collectAsStateWithLifecycle()
    val order = (ordersState as? UiState.Success)?.data?.firstOrNull { it.id == orderId }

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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Order Tracking", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (order == null) {
            EmptyStateView(title = "Tracking Unavailable", subtitle = "Order details were not found.")
        } else {
            val status = order.fulfillmentStatus.uppercase()
            val steps = listOf(
                "Checkout Initiated" to true,
                "Order Confirmed by Atelier" to (status != "CHECKOUT_OPENED"),
                "Packed & Dispatched" to (status == "FULFILLED" || status == "IN_TRANSIT" || status == "DELIVERED"),
                "Delivered (COD Settled)" to (status == "DELIVERED"),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GlassCard(contentPadding = PaddingValues(20.dp)) {
                    Text(order.orderNumber, style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (!order.trackingNumber.isNullOrBlank()) {
                            "Courier Tracking #: ${order.trackingNumber}"
                        } else {
                            "Tracking number will appear once Dawood Designers dispatches your parcel."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    steps.forEach { (label, completed) ->
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (completed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (completed) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }

                if (!order.trackingUrl.isNullOrBlank()) {
                    Button(
                        onClick = { CustomTabsLauncher.openCheckoutUrl(context, order.trackingUrl) },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text("Open Courier Tracking Link")
                    }
                }
            }
        }
    }
}
