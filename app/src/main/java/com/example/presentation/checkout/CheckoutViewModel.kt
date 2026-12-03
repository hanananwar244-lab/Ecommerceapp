package com.example.presentation.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.CustomerOrder
import com.example.domain.model.DeliveryAddressInput
import com.example.domain.model.ShoppingCart
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CartRepository
import com.example.domain.repository.CustomerRepository
import com.example.domain.repository.OrderRepository
import com.example.utils.ShopifyConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CheckoutEvent {
    data class LaunchStoreCheckout(val checkoutUrl: String) : CheckoutEvent
    data class ShowError(val message: String) : CheckoutEvent
}

enum class CheckoutOutcome {
    FORM,
    AWAITING_COMPLETION,
    CONFIRMED,
}

data class CheckoutUiState(
    val address: DeliveryAddressInput = DeliveryAddressInput(),
    val isSubmitting: Boolean = false,
    val isCheckoutConfigured: Boolean = ShopifyConfig.isConfigured,
    val validationError: String? = null,
    val pendingCheckoutUrl: String? = null,
    val pendingCartSnapshot: ShoppingCart? = null,
    val pendingAddressSnapshot: DeliveryAddressInput? = null,
    val confirmedOrder: CustomerOrder? = null,
    val outcome: CheckoutOutcome = CheckoutOutcome.FORM,
)

class CheckoutViewModel(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val customerRepository: CustomerRepository,
    private val authRepository: AuthRepository,
    private val isStoreCheckoutConfigured: () -> Boolean = { ShopifyConfig.isConfigured },
) : ViewModel() {

    val cart: StateFlow<ShoppingCart> = cartRepository.cart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShoppingCart())

    private val _uiState = MutableStateFlow(
        CheckoutUiState(isCheckoutConfigured = isStoreCheckoutConfigured())
    )
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CheckoutEvent>()
    val events = _events.asSharedFlow()

    init {
        prefillFromAuthenticatedProfile()
    }

    private fun prefillFromAuthenticatedProfile() {
        val user = authRepository.currentUser ?: return
        viewModelScope.launch {
            val profile = runCatching { customerRepository.observeProfile(user.uid).firstOrNull() }.getOrNull()
            val savedAddress = runCatching {
                customerRepository.observeAddresses(user.uid).firstOrNull()
            }.getOrNull()?.let { list ->
                list.firstOrNull { it.defaultAddress } ?: list.firstOrNull()
            }

            _uiState.value = _uiState.value.copy(
                address = DeliveryAddressInput(
                    fullName = savedAddress?.fullName?.ifBlank { user.displayName } ?: user.displayName,
                    phone = savedAddress?.phone ?: profile?.phone.orEmpty(),
                    email = user.email.orEmpty(),
                    province = savedAddress?.province ?: "Punjab",
                    city = savedAddress?.city.orEmpty(),
                    area = savedAddress?.area.orEmpty(),
                    streetAddress = savedAddress?.streetAddress.orEmpty(),
                    postalCode = savedAddress?.postalCode.orEmpty(),
                    deliveryInstructions = savedAddress?.deliveryInstructions.orEmpty(),
                )
            )
        }
    }

    fun updateAddress(transform: (DeliveryAddressInput) -> DeliveryAddressInput) {
        _uiState.value = _uiState.value.copy(
            address = transform(_uiState.value.address),
            validationError = null,
        )
    }

    fun proceedToCodCheckout() {
        val addr = _uiState.value.address
        val validationMsg = validate(addr)
        if (validationMsg != null) {
            _uiState.value = _uiState.value.copy(validationError = validationMsg)
            return
        }

        val currentCart = cart.value
        if (currentCart.lines.isEmpty()) {
            _uiState.value = _uiState.value.copy(validationError = "Your shopping bag is empty.")
            return
        }

        val configured = isStoreCheckoutConfigured()
        if (!configured) {
            _uiState.value = _uiState.value.copy(
                isCheckoutConfigured = false,
                isSubmitting = false,
                validationError = "Live order submission requires store checkout API credentials. Your delivery details and Rs. 200 delivery total are ready—no order has been placed.",
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isCheckoutConfigured = true,
                isSubmitting = true,
                validationError = null,
            )
            cartRepository.prepareCheckout(addr).fold(
                onSuccess = { preparedCart ->
                    val checkoutUrl = preparedCart.checkoutUrl
                    if (checkoutUrl.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            validationError = "Checkout session could not be initialized. Please refresh your bag and try again.",
                        )
                        return@fold
                    }

                    // Do NOT write an order record before checkout is actually completed by the customer.
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        pendingCheckoutUrl = checkoutUrl,
                        pendingCartSnapshot = preparedCart,
                        pendingAddressSnapshot = addr,
                        outcome = CheckoutOutcome.AWAITING_COMPLETION,
                    )
                    _events.emit(CheckoutEvent.LaunchStoreCheckout(checkoutUrl))
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    _events.emit(
                        CheckoutEvent.ShowError(
                            err.localizedMessage ?: "Failed to prepare Cash on Delivery checkout."
                        )
                    )
                },
            )
        }
    }

    fun onReturnedFromCheckout() {
        val state = _uiState.value
        if (state.outcome == CheckoutOutcome.FORM || state.outcome == CheckoutOutcome.CONFIRMED) return
        val pendingCart = state.pendingCartSnapshot ?: return
        val pendingAddress = state.pendingAddressSnapshot ?: return

        viewModelScope.launch {
            val refreshed = cartRepository.refreshCart().getOrNull()
            // Record order ONLY when the live store backend actually completed checkout and cleared the cart.
            if (refreshed != null && refreshed.lines.isEmpty()) {
                cartRepository.clearLocalCartReference()
                val recorded = orderRepository.recordPendingShopifyCheckoutOrder(
                    userId = authRepository.currentUser?.uid,
                    cart = pendingCart,
                    address = pendingAddress,
                ).getOrNull()
                _uiState.value = _uiState.value.copy(
                    confirmedOrder = recorded,
                    outcome = CheckoutOutcome.CONFIRMED,
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    outcome = CheckoutOutcome.AWAITING_COMPLETION,
                )
            }
        }
    }

    fun resetCheckoutState() {
        _uiState.value = _uiState.value.copy(
            pendingCheckoutUrl = null,
            pendingCartSnapshot = null,
            pendingAddressSnapshot = null,
            confirmedOrder = null,
            outcome = CheckoutOutcome.FORM,
        )
    }

    private fun validate(address: DeliveryAddressInput): String? {
        if (address.fullName.trim().length < 2) return "Please enter your full name."
        val digitsOnly = address.phone.filter { it.isDigit() }
        if (digitsOnly.length < 10) return "Please enter a valid Pakistan mobile number (e.g. 03001234567)."
        if (address.province.isBlank()) return "Please select your province."
        if (address.city.trim().length < 2) return "Please enter your city."
        if (address.area.trim().length < 2) return "Please enter your area or sector."
        if (address.streetAddress.trim().length < 5) return "Please enter your complete delivery address."
        return null
    }
}
