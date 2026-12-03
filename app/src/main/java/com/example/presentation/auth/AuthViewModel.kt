package com.example.presentation.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.firebase.AuthCancelledException
import com.example.domain.model.AuthUser
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CustomerRepository
import com.example.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val customerRepository: CustomerRepository,
    private val wishlistRepository: WishlistRepository,
) : ViewModel() {

    val currentUser: StateFlow<AuthUser?> = authRepository.authUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), authRepository.currentUser)

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    fun attemptStartupAutoSignIn(context: Context) {
        viewModelScope.launch {
            val signedIn = authRepository.attemptAutoSignIn(context)
            if (signedIn) {
                authRepository.currentUser?.let { syncUserOnSignIn(it) }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            authRepository.signInWithGoogle(activityContext).fold(
                onSuccess = { user ->
                    syncUserOnSignIn(user)
                    _authUiState.value = AuthUiState(isLoading = false)
                    onSuccess()
                },
                onFailure = { err ->
                    val message = if (err is AuthCancelledException) {
                        null
                    } else {
                        err.localizedMessage ?: "Google Sign-In failed. Please try again."
                    }
                    _authUiState.value = AuthUiState(isLoading = false, errorMessage = message)
                },
            )
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            authRepository.signInWithEmail(email, password).fold(
                onSuccess = { user ->
                    syncUserOnSignIn(user)
                    _authUiState.value = AuthUiState(isLoading = false)
                    onSuccess()
                },
                onFailure = { err ->
                    _authUiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Sign-in failed. Please try again.",
                    )
                },
            )
        }
    }

    fun signUpWithEmail(fullName: String, email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            authRepository.signUpWithEmail(fullName, email, password).fold(
                onSuccess = { user ->
                    syncUserOnSignIn(user)
                    _authUiState.value = AuthUiState(isLoading = false)
                    onSuccess()
                },
                onFailure = { err ->
                    _authUiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Account creation failed.",
                    )
                },
            )
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            authRepository.sendPasswordReset(email).fold(
                onSuccess = {
                    _authUiState.value = AuthUiState(
                        isLoading = false,
                        infoMessage = "Password reset link sent to ${email.trim()}. Please check your inbox.",
                    )
                },
                onFailure = { err ->
                    _authUiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Unable to send reset email.",
                    )
                },
            )
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            authRepository.signOut(context)
            _authUiState.value = AuthUiState()
        }
    }

    fun clearMessages() {
        _authUiState.value = _authUiState.value.copy(errorMessage = null, infoMessage = null)
    }

    private suspend fun syncUserOnSignIn(user: AuthUser) {
        customerRepository.ensureProfileExists(user)
        wishlistRepository.syncGuestWishlistToUser(user.uid)
    }
}
