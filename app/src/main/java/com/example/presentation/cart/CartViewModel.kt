package com.example.presentation.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ShoppingCart
import com.example.domain.repository.CartRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CartViewModel(
    private val cartRepository: CartRepository,
) : ViewModel() {

    val cart: StateFlow<ShoppingCart> = cartRepository.cart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShoppingCart())

    private val _isUpdating = MutableStateFlow(false)
    val isUpdating: StateFlow<Boolean> = _isUpdating.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    fun refresh() {
        viewModelScope.launch {
            _isUpdating.value = true
            cartRepository.refreshCart().onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not refresh bag.")
            }
            _isUpdating.value = false
        }
    }

    fun updateQuantity(lineId: String, quantity: Int) {
        viewModelScope.launch {
            _isUpdating.value = true
            cartRepository.updateLineQuantity(lineId, quantity).onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not update quantity.")
            }
            _isUpdating.value = false
        }
    }

    fun removeLine(lineId: String) {
        viewModelScope.launch {
            _isUpdating.value = true
            cartRepository.removeLine(lineId).onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not remove item.")
            }
            _isUpdating.value = false
        }
    }
}
