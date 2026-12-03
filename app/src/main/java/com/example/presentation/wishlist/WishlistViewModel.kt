package com.example.presentation.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.UiState
import com.example.domain.model.WishlistProduct
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CartRepository
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.WishlistRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistViewModel(
    private val wishlistRepository: WishlistRepository,
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val wishlistState: StateFlow<UiState<List<WishlistProduct>>> = authRepository.authUserFlow
        .map { it?.uid }
        .flatMapLatest { uid -> wishlistRepository.observeWishlist(uid) }
        .map<List<WishlistProduct>, UiState<List<WishlistProduct>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load wishlist."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun remove(productId: String) {
        viewModelScope.launch {
            val uid = authRepository.currentUser?.uid
            wishlistRepository.removeFromWishlist(uid, productId).onFailure {
                _events.emit(it.localizedMessage ?: "Unable to remove item.")
            }
        }
    }

    fun moveToCart(item: WishlistProduct, onNeedsVariantSelection: (String) -> Unit) {
        viewModelScope.launch {
            productRepository.getProductByHandle(item.productHandle).fold(
                onSuccess = { product ->
                    val available = product.variants.filter { it.availableForSale }
                    if (available.isEmpty()) {
                        _events.emit("This item is currently sold out.")
                    } else if (available.size == 1 && product.options.all { it.values.size <= 1 }) {
                        cartRepository.addToCart(available.first().id, 1).fold(
                            onSuccess = {
                                wishlistRepository.removeFromWishlist(authRepository.currentUser?.uid, item.productId)
                                _events.emit("${item.title} moved to bag")
                            },
                            onFailure = { err ->
                                _events.emit(err.localizedMessage ?: "Could not add to bag.")
                            },
                        )
                    } else {
                        onNeedsVariantSelection(item.productHandle)
                    }
                },
                onFailure = {
                    onNeedsVariantSelection(item.productHandle)
                },
            )
        }
    }
}
