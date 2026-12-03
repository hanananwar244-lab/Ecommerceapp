package com.example.presentation.checkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.presentation.components.GlassCard
import com.example.ui.theme.ManropeFontFamily
import com.example.utils.CustomTabsLauncher
import com.example.utils.Formatters
import com.example.utils.PakistanAddressCatalog
import com.example.utils.ShopifyConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    viewModel: CheckoutViewModel,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onShowSnackbar: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var provinceExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CheckoutEvent.LaunchStoreCheckout -> {
                    val launched = CustomTabsLauncher.openCheckoutUrl(context, event.checkoutUrl)
                    if (!launched) {
                        onShowSnackbar("Could not open browser for Dawood Designers checkout.")
                    }
                }
                is CheckoutEvent.ShowError -> onShowSnackbar(event.message)
            }
        }
    }

    // Verify real checkout completion when user returns from browser checkout session
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onReturnedFromCheckout()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Pakistan COD Checkout", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (isSignedIn) "Signed-in Express Checkout" else "Guest Checkout Enabled",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        if (state.outcome != CheckoutOutcome.FORM) {
            val isConfirmed = state.outcome == CheckoutOutcome.CONFIRMED
            val confirmed = state.confirmedOrder
            val pendingCart = state.pendingCartSnapshot
            val deliverySummary = confirmed?.shippingAddressSummary ?: state.pendingAddressSnapshot?.let { addr ->
                "${addr.streetAddress}, ${addr.area}, ${addr.city}, ${addr.province}"
            }.orEmpty()
            val itemsSummary = confirmed?.itemsSummary
                ?: pendingCart?.lines?.joinToString(", ") { "${it.title} ×${it.quantity}" }.orEmpty()
            val totalPkr = confirmed?.totalPkr ?: pendingCart?.total?.amount ?: cart.total.amount

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GlassCard(contentPadding = PaddingValues(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (isConfirmed) Icons.Outlined.CheckCircle else Icons.Outlined.PendingActions,
                            contentDescription = null,
                            tint = if (isConfirmed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp),
                        )
                        Column {
                            Text(
                                text = if (isConfirmed) "Order Confirmed" else "Checkout Session Opened",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = if (isConfirmed) {
                                    "Thank you for shopping with Dawood Designers. Your Cash on Delivery order is confirmed."
                                } else {
                                    "Your order is not placed yet. Complete Cash on Delivery confirmation in the Dawood Designers checkout page below."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (confirmed != null) {
                        Text("Order #: ${confirmed.orderNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (itemsSummary.isNotBlank()) {
                        Text("Items: $itemsSummary", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (deliverySummary.isNotBlank()) {
                        Text("Delivery: $deliverySummary", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Payment Method: Cash on Delivery (COD)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Delivery Charges: ${Formatters.formatPkr(ShopifyConfig.STANDARD_DELIVERY_FEE_PKR)}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Total Payable: ${Formatters.formatPkr(totalPkr)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeFontFamily),
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text("Estimated Delivery: 2–5 working days across Pakistan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }

                if (!isConfirmed && !state.pendingCheckoutUrl.isNullOrBlank()) {
                    Button(
                        onClick = { CustomTabsLauncher.openCheckoutUrl(context, state.pendingCheckoutUrl!!) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text("Resume Dawood Designers Checkout")
                    }
                    OutlinedButton(
                        onClick = viewModel::resetCheckoutState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Edit Delivery Details")
                    }
                }

                if (!isSignedIn) {
                    GlassCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Save Future Orders & Addresses?", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Sign in with Google anytime to save your Pakistan addresses and track orders in one place.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onNavigateToSignIn,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Text("Sign in with Google")
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.resetCheckoutState()
                        onContinueShopping()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("checkout_continue_shopping_button"),
                ) {
                    Text(stringResource(R.string.action_continue_shopping))
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!state.isCheckoutConfigured) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Store Checkout API Pending Configuration",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "Your bag items, delivery form, and Rs. 200 delivery charges are ready. Final order placement will activate once Dawood Designers store API credentials are configured.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            if (!isSignedIn) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = stringResource(R.string.guest_checkout_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Text("Delivery Details (Pakistan)", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = state.address.fullName,
                onValueChange = { v -> viewModel.updateAddress { it.copy(fullName = v) } },
                label = { Text("Full Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_fullname_input"),
            )

            OutlinedTextField(
                value = state.address.phone,
                onValueChange = { v -> viewModel.updateAddress { it.copy(phone = v) } },
                label = { Text("Mobile Number * (e.g. 03001234567)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input"),
            )

            OutlinedTextField(
                value = state.address.email,
                onValueChange = { v -> viewModel.updateAddress { it.copy(email = v) } },
                label = { Text("Email (Optional for order updates)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            ExposedDropdownMenuBox(
                expanded = provinceExpanded,
                onExpandedChange = { provinceExpanded = !provinceExpanded },
            ) {
                OutlinedTextField(
                    value = state.address.province,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Province / Territory *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = provinceExpanded,
                    onDismissRequest = { provinceExpanded = false },
                ) {
                    PakistanAddressCatalog.provinces.forEach { province ->
                        DropdownMenuItem(
                            text = { Text(province) },
                            onClick = {
                                viewModel.updateAddress { it.copy(province = province) }
                                provinceExpanded = false
                            },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.address.city,
                    onValueChange = { v -> viewModel.updateAddress { it.copy(city = v) } },
                    label = { Text("City *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("checkout_city_input"),
                )
                OutlinedTextField(
                    value = state.address.postalCode,
                    onValueChange = { v -> viewModel.updateAddress { it.copy(postalCode = v) } },
                    label = { Text("Postal Code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }

            OutlinedTextField(
                value = state.address.area,
                onValueChange = { v -> viewModel.updateAddress { it.copy(area = v) } },
                label = { Text("Area / Sector / Town *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_area_input"),
            )

            OutlinedTextField(
                value = state.address.streetAddress,
                onValueChange = { v -> viewModel.updateAddress { it.copy(streetAddress = v) } },
                label = { Text("Complete Delivery Address *") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("checkout_street_input"),
            )

            OutlinedTextField(
                value = state.address.deliveryInstructions,
                onValueChange = { v -> viewModel.updateAddress { it.copy(deliveryInstructions = v) } },
                label = { Text("Delivery Instructions (Optional)") },
                modifier = Modifier.fillMaxWidth(),
            )

            // Payment Method Card
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column {
                        Text("Payment Method", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Cash on Delivery (COD) — Pay in cash (Rs.) upon delivery from Dawood Designers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Order Summary (synchronized with Bag: Subtotal, Discount, Delivery Charges PKR 200, Total Payable)
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("Order Items (${cart.totalQuantity})", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                cart.lines.forEach { line ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${line.title} ×${line.quantity}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = Formatters.formatPkr(line.lineTotal.amount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Product Subtotal", style = MaterialTheme.typography.bodyMedium)
                    Text(Formatters.formatPkr(cart.subtotal.amount), style = MaterialTheme.typography.bodyMedium)
                }
                val discountAmt = cart.discountAmount?.amount ?: 0.0
                if (discountAmt > 0.01) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (cart.discountCodes.isNotEmpty()) {
                                "Discount (${cart.discountCodes.joinToString(", ")})"
                            } else "Discount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "- ${Formatters.formatPkr(discountAmt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Delivery Charges", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = Formatters.formatPkr(
                            cart.estimatedShipping?.amount ?: ShopifyConfig.STANDARD_DELIVERY_FEE_PKR
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Total Payable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = Formatters.formatPkr(cart.total.amount),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeFontFamily),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            state.validationError?.let { errorMsg ->
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("checkout_validation_error"),
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
        ) {
            Button(
                onClick = viewModel::proceedToCodCheckout,
                enabled = !state.isSubmitting && cart.lines.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(52.dp)
                    .testTag("checkout_submit_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isCheckoutConfigured) {
                            stringResource(R.string.action_place_order_cod)
                        } else {
                            "Checkout API Setup Required"
                        }
                    )
                }
            }
        }
    }
}
