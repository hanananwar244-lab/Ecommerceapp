package com.example.data.repository

import android.net.Uri
import com.example.data.local.LocalPreferencesStore
import com.example.data.remote.shopify.CartBuyerIdentityUpdateDataDto
import com.example.data.remote.shopify.CartCreateDataDto
import com.example.data.remote.shopify.CartLinesAddDataDto
import com.example.data.remote.shopify.CartLinesRemoveDataDto
import com.example.data.remote.shopify.CartLinesUpdateDataDto
import com.example.data.remote.shopify.CartNoteUpdateDataDto
import com.example.data.remote.shopify.CartQueryDataDto
import com.example.data.remote.shopify.ShopifyApiException
import com.example.data.remote.shopify.ShopifyGraphQLQueries
import com.example.data.remote.shopify.ShopifyMappers.toDomain
import com.example.data.remote.shopify.ShopifyService
import com.example.domain.model.CartLine
import com.example.domain.model.DeliveryAddressInput
import com.example.domain.model.Money
import com.example.domain.model.Product
import com.example.domain.model.ShoppingCart
import com.example.domain.repository.CartRepository
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ShopifyCartRepository(
    private val shopifyService: ShopifyService,
    private val localStore: LocalPreferencesStore,
    private val findProductByVariantId: (String) -> Product? = { null },
) : CartRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _cart = MutableStateFlow(ShoppingCart())
    override val cart: Flow<ShoppingCart> = _cart.asStateFlow()

    init {
        scope.launch {
            refreshCart()
        }
    }

    override suspend fun refreshCart(): Result<ShoppingCart> {
        return try {
            if (!ShopifyConfig.isConfigured) {
                val rawRestored = localStore.getLocalCart() ?: ShoppingCart()
                val restored = if (rawRestored.lines.isEmpty()) {
                    ShoppingCart()
                } else {
                    rebuildLocalCart(rawRestored.lines, null)
                }
                _cart.value = restored
                return Result.success(restored)
            }

            val savedId = localStore.shopifyCartId.firstOrNull() ?: return Result.success(_cart.value)
            val resp = shopifyService.execute(
                query = ShopifyGraphQLQueries.CART_QUERY,
                variables = mapOf("id" to JsonPrimitive(savedId)),
                dataSerializer = CartQueryDataDto.serializer(),
            )
            val cartDto = resp.cart
            if (cartDto == null) {
                localStore.setShopifyCartId(null)
                _cart.value = ShoppingCart()
            } else {
                _cart.value = cartDto.toDomain()
            }
            Result.success(_cart.value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addToCart(variantId: String, quantity: Int): Result<ShoppingCart> {
        return try {
            if (!ShopifyConfig.isConfigured) {
                val product = findProductByVariantId(variantId)
                val variant = product?.variants?.firstOrNull { it.id == variantId }
                val current = _cart.value
                val existingLine = current.lines.firstOrNull { it.merchandiseId == variantId }
                val unitPrice = variant?.price ?: existingLine?.price ?: product?.price ?: Money(0.0)
                val updatedLines = if (existingLine != null) {
                    current.lines.map { line ->
                        if (line.merchandiseId == variantId) {
                            val newQty = line.quantity + quantity
                            line.copy(
                                quantity = newQty,
                                lineTotal = Money(unitPrice.amount * newQty, unitPrice.currencyCode),
                            )
                        } else line
                    }
                } else {
                    current.lines + CartLine(
                        id = "local_line_$variantId",
                        merchandiseId = variantId,
                        productId = product?.id ?: variantId,
                        productHandle = product?.handle ?: "",
                        title = product?.title ?: "Dawood Designers Item",
                        variantTitle = variant?.title ?: "Default",
                        selectedOptions = variant?.selectedOptions.orEmpty(),
                        quantity = quantity,
                        price = unitPrice,
                        lineTotal = Money(unitPrice.amount * quantity, unitPrice.currencyCode),
                        imageUrl = variant?.imageUrl ?: product?.primaryImageUrl,
                        availableForSale = variant?.availableForSale ?: true,
                    )
                }
                val updated = rebuildLocalCart(updatedLines, buildPermalinkCheckoutUrl(updatedLines, null))
                _cart.value = updated
                localStore.saveLocalCart(updated)
                return Result.success(updated)
            }

            val existingCartId = _cart.value.id ?: localStore.shopifyCartId.firstOrNull()
            val updated = if (existingCartId.isNullOrBlank()) {
                val input = buildJsonObject {
                    put("lines", buildJsonArray {
                        add(buildJsonObject {
                            put("merchandiseId", variantId)
                            put("quantity", quantity)
                        })
                    })
                }
                val resp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.CART_CREATE,
                    variables = mapOf("input" to input),
                    dataSerializer = CartCreateDataDto.serializer(),
                )
                val payload = resp.cartCreate
                val errors = payload?.userErrors.orEmpty()
                if (errors.isNotEmpty()) {
                    throw ShopifyApiException(errors.joinToString("; ") { it.message })
                }
                val domain = payload?.cart?.toDomain()
                    ?: throw ShopifyApiException("Unable to create shopping bag.")
                localStore.setShopifyCartId(domain.id)
                domain
            } else {
                val lines = JsonArray(
                    listOf(
                        buildJsonObject {
                            put("merchandiseId", variantId)
                            put("quantity", quantity)
                        }
                    )
                )
                val resp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.CART_LINES_ADD,
                    variables = mapOf(
                        "cartId" to JsonPrimitive(existingCartId),
                        "lines" to lines,
                    ),
                    dataSerializer = CartLinesAddDataDto.serializer(),
                )
                val payload = resp.cartLinesAdd
                val errors = payload?.userErrors.orEmpty()
                if (errors.isNotEmpty()) {
                    throw ShopifyApiException(errors.joinToString("; ") { it.message })
                }
                payload?.cart?.toDomain()
                    ?: throw ShopifyApiException("Unable to add item to shopping bag.")
            }
            _cart.value = updated
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateLineQuantity(lineId: String, quantity: Int): Result<ShoppingCart> {
        if (quantity <= 0) return removeLine(lineId)
        if (!ShopifyConfig.isConfigured) {
            val updatedLines = _cart.value.lines.map { line ->
                if (line.id == lineId) {
                    line.copy(
                        quantity = quantity,
                        lineTotal = Money(line.price.amount * quantity, line.price.currencyCode),
                    )
                } else line
            }
            val updated = rebuildLocalCart(updatedLines, buildPermalinkCheckoutUrl(updatedLines, null))
            _cart.value = updated
            localStore.saveLocalCart(updated)
            return Result.success(updated)
        }

        val cartId = _cart.value.id ?: localStore.shopifyCartId.firstOrNull()
            ?: return Result.failure(IllegalStateException("Cart is empty."))
        return try {
            val lines = JsonArray(
                listOf(
                    buildJsonObject {
                        put("id", lineId)
                        put("quantity", quantity)
                    }
                )
            )
            val resp = shopifyService.execute(
                query = ShopifyGraphQLQueries.CART_LINES_UPDATE,
                variables = mapOf(
                    "cartId" to JsonPrimitive(cartId),
                    "lines" to lines,
                ),
                dataSerializer = CartLinesUpdateDataDto.serializer(),
            )
            val payload = resp.cartLinesUpdate
            val errors = payload?.userErrors.orEmpty()
            if (errors.isNotEmpty()) {
                throw ShopifyApiException(errors.joinToString("; ") { it.message })
            }
            val updated = payload?.cart?.toDomain()
                ?: throw ShopifyApiException("Failed to update cart quantity.")
            _cart.value = updated
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun removeLine(lineId: String): Result<ShoppingCart> {
        if (!ShopifyConfig.isConfigured) {
            val updatedLines = _cart.value.lines.filterNot { it.id == lineId }
            val updated = rebuildLocalCart(updatedLines, buildPermalinkCheckoutUrl(updatedLines, null))
            _cart.value = updated
            localStore.saveLocalCart(updated)
            return Result.success(updated)
        }

        val cartId = _cart.value.id ?: localStore.shopifyCartId.firstOrNull()
            ?: return Result.failure(IllegalStateException("Cart is empty."))
        return try {
            val resp = shopifyService.execute(
                query = ShopifyGraphQLQueries.CART_LINES_REMOVE,
                variables = mapOf(
                    "cartId" to JsonPrimitive(cartId),
                    "lineIds" to JsonArray(listOf(JsonPrimitive(lineId))),
                ),
                dataSerializer = CartLinesRemoveDataDto.serializer(),
            )
            val payload = resp.cartLinesRemove
            val errors = payload?.userErrors.orEmpty()
            if (errors.isNotEmpty()) {
                throw ShopifyApiException(errors.joinToString("; ") { it.message })
            }
            val updated = payload?.cart?.toDomain() ?: ShoppingCart()
            _cart.value = updated
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun prepareCheckout(address: DeliveryAddressInput): Result<ShoppingCart> {
        if (!ShopifyConfig.isConfigured) {
            return Result.failure(
                com.example.data.remote.shopify.ShopifyConfigMissingException()
            )
        }

        val cartId = _cart.value.id ?: localStore.shopifyCartId.firstOrNull()
            ?: return Result.failure(IllegalStateException("Your shopping bag is empty."))
        return try {
            val nameParts = address.fullName.trim().split(" ", limit = 2)
            val firstName = nameParts.firstOrNull().orEmpty()
            val lastName = nameParts.getOrNull(1).orEmpty().ifBlank { firstName }

            val buyerIdentity: JsonObject = buildJsonObject {
                put("countryCode", "PK")
                if (address.email.isNotBlank()) {
                    put("email", address.email.trim())
                }
                if (address.phone.isNotBlank()) {
                    put("phone", normalizePakistanPhone(address.phone))
                }
                put("deliveryAddressPreferences", buildJsonArray {
                    add(buildJsonObject {
                        put("deliveryAddress", buildJsonObject {
                            put("firstName", firstName)
                            put("lastName", lastName)
                            put("address1", "${address.streetAddress.trim()}, ${address.area.trim()}")
                            put("city", address.city.trim())
                            put("province", address.province.trim())
                            put("country", "PK")
                            if (address.postalCode.isNotBlank()) {
                                put("zip", address.postalCode.trim())
                            }
                            if (address.phone.isNotBlank()) {
                                put("phone", normalizePakistanPhone(address.phone))
                            }
                        })
                    })
                })
            }

            val resp = shopifyService.execute(
                query = ShopifyGraphQLQueries.CART_BUYER_IDENTITY_UPDATE,
                variables = mapOf(
                    "cartId" to JsonPrimitive(cartId),
                    "buyerIdentity" to buyerIdentity,
                ),
                dataSerializer = CartBuyerIdentityUpdateDataDto.serializer(),
            )
            val payload = resp.cartBuyerIdentityUpdate
            val errors = payload?.userErrors.orEmpty()
            if (errors.isNotEmpty()) {
                throw ShopifyApiException(errors.joinToString("; ") { it.message })
            }

            var updated = payload?.cart?.toDomain() ?: _cart.value

            val noteText = buildString {
                append("Preferred Payment: Cash on Delivery (COD)")
                if (address.deliveryInstructions.isNotBlank()) {
                    append(" | Notes: ")
                    append(address.deliveryInstructions.trim())
                }
            }
            runCatching {
                val noteResp = shopifyService.execute(
                    query = ShopifyGraphQLQueries.CART_NOTE_UPDATE,
                    variables = mapOf(
                        "cartId" to JsonPrimitive(cartId),
                        "note" to JsonPrimitive(noteText),
                    ),
                    dataSerializer = CartNoteUpdateDataDto.serializer(),
                )
                noteResp.cartNoteUpdate?.cart?.toDomain()?.let { updated = it }
            }

            _cart.value = updated
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearLocalCartReference() {
        localStore.setShopifyCartId(null)
        localStore.saveLocalCart(null)
        _cart.value = ShoppingCart()
    }

    private fun rebuildLocalCart(lines: List<CartLine>, checkoutUrl: String?): ShoppingCart {
        val subtotalAmount = lines.sumOf { it.lineTotal.amount }
        val totals = com.example.data.remote.shopify.ShopifyMappers.computeCartTotals(
            subtotal = Money(subtotalAmount, "PKR"),
            backendTotal = Money(subtotalAmount, "PKR"),
            hasItems = lines.isNotEmpty(),
        )
        return ShoppingCart(
            id = if (lines.isEmpty()) null else "local_bag",
            checkoutUrl = checkoutUrl,
            lines = lines,
            subtotal = totals.subtotal,
            discountAmount = totals.discountAmount,
            estimatedShipping = totals.estimatedShipping,
            total = totals.total,
        )
    }

    private fun buildPermalinkCheckoutUrl(
        lines: List<CartLine>,
        address: DeliveryAddressInput?,
    ): String? {
        if (lines.isEmpty()) return null
        val itemsParam = lines.joinToString(",") { line ->
            val numericId = line.merchandiseId.substringAfterLast("/")
            "$numericId:${line.quantity}"
        }
        val uriBuilder = Uri.parse("${ShopifyConfig.STORE_URL}/cart/$itemsParam").buildUpon()
        if (address != null) {
            val nameParts = address.fullName.trim().split(" ", limit = 2)
            val firstName = nameParts.firstOrNull().orEmpty()
            val lastName = nameParts.getOrNull(1).orEmpty().ifBlank { firstName }
            if (address.email.isNotBlank()) {
                uriBuilder.appendQueryParameter("checkout[email]", address.email.trim())
            }
            uriBuilder.appendQueryParameter("checkout[shipping_address][first_name]", firstName)
            uriBuilder.appendQueryParameter("checkout[shipping_address][last_name]", lastName)
            uriBuilder.appendQueryParameter(
                "checkout[shipping_address][address1]",
                "${address.streetAddress.trim()}, ${address.area.trim()}",
            )
            uriBuilder.appendQueryParameter("checkout[shipping_address][city]", address.city.trim())
            uriBuilder.appendQueryParameter("checkout[shipping_address][province]", address.province.trim())
            uriBuilder.appendQueryParameter("checkout[shipping_address][country]", "Pakistan")
            if (address.postalCode.isNotBlank()) {
                uriBuilder.appendQueryParameter("checkout[shipping_address][zip]", address.postalCode.trim())
            }
            if (address.phone.isNotBlank()) {
                uriBuilder.appendQueryParameter(
                    "checkout[shipping_address][phone]",
                    normalizePakistanPhone(address.phone),
                )
            }
            val note = buildString {
                append("Cash on Delivery (COD)")
                if (address.deliveryInstructions.isNotBlank()) {
                    append(" | ")
                    append(address.deliveryInstructions.trim())
                }
            }
            uriBuilder.appendQueryParameter("note", note)
        }
        return uriBuilder.build().toString()
    }

    private fun normalizePakistanPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() || it == '+' }
        return when {
            digits.startsWith("+92") -> digits
            digits.startsWith("92") && digits.length >= 11 -> "+$digits"
            digits.startsWith("0") && digits.length >= 10 -> "+92${digits.drop(1)}"
            else -> digits
        }
    }
}
