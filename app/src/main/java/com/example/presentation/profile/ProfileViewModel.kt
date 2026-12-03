package com.example.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AppNotification
import com.example.domain.model.CustomerOrder
import com.example.domain.model.CustomerProfile
import com.example.domain.model.SavedAddress
import com.example.domain.model.UiState
import com.example.domain.repository.CustomerRepository
import com.example.domain.repository.NotificationRepository
import com.example.domain.repository.OrderRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val currentUserId: String,
    private val customerRepository: CustomerRepository,
    private val orderRepository: OrderRepository,
    private val notificationRepository: NotificationRepository,
) : ViewModel() {

    val profileState: StateFlow<UiState<CustomerProfile?>> = customerRepository
        .observeProfile(currentUserId)
        .map<CustomerProfile?, UiState<CustomerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load profile."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val addressesState: StateFlow<UiState<List<SavedAddress>>> = customerRepository
        .observeAddresses(currentUserId)
        .map<List<SavedAddress>, UiState<List<SavedAddress>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load addresses."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ordersState: StateFlow<UiState<List<CustomerOrder>>> = orderRepository
        .observeOrders(currentUserId)
        .map<List<CustomerOrder>, UiState<List<CustomerOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load orders."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = notificationRepository
        .observeNotifications(currentUserId)
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load notifications."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    fun updateProfile(
        displayName: String,
        phone: String,
        shopifyCustomerEmail: String?,
        notificationsEnabled: Boolean,
    ) {
        viewModelScope.launch {
            customerRepository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                phone = phone,
                shopifyCustomerEmail = shopifyCustomerEmail,
                notificationsEnabled = notificationsEnabled,
            ).fold(
                onSuccess = { _messages.emit("Profile updated") },
                onFailure = { _messages.emit(it.localizedMessage ?: "Unable to update profile.") },
            )
        }
    }

    fun saveAddress(address: SavedAddress, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            customerRepository.saveAddress(currentUserId, address).fold(
                onSuccess = {
                    _messages.emit("Address saved")
                    onDone()
                },
                onFailure = { _messages.emit(it.localizedMessage ?: "Unable to save address.") },
            )
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            customerRepository.deleteAddress(currentUserId, addressId).fold(
                onSuccess = { _messages.emit("Address removed") },
                onFailure = { _messages.emit(it.localizedMessage ?: "Unable to delete address.") },
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(currentUserId, notificationId)
        }
    }
}
