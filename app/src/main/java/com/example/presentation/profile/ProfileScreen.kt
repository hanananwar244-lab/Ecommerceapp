package com.example.presentation.profile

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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ThemePreference
import com.example.domain.model.AuthUser
import com.example.domain.model.CustomerProfile
import com.example.domain.model.UiState
import com.example.presentation.auth.AuthViewModel
import com.example.presentation.components.GlassCard
import com.example.presentation.components.SmoothStoreImage

@Composable
fun GuestAccountScreen(
    authViewModel: AuthViewModel,
    themePreference: ThemePreference,
    onChangeTheme: (ThemePreference) -> Unit,
    onNavigateToSignIn: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToTerms: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val authUi by authViewModel.authUiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Spacer(modifier = Modifier.statusBarsPadding())
            Text("Account", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            GlassCard(contentPadding = PaddingValues(20.dp)) {
                Text("Welcome to Dawood Designers", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Sign in or create an account to sync your wishlist, manage Pakistan delivery addresses, and track your orders across devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onNavigateToSignIn,
                    enabled = !authUi.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("account_sign_in_button"),
                ) {
                    Text("Sign In / Create Account")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { authViewModel.signInWithGoogle(context) },
                    enabled = !authUi.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("account_google_sign_in_button"),
                ) {
                    Text(if (authUi.isLoading) "Signing in..." else "Continue with Google")
                }
                authUi.errorMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            ThemePreferenceCard(themePreference = themePreference, onChangeTheme = onChangeTheme)
        }

        item {
            AccountMenuCard(
                isSignedIn = false,
                onMyOrders = {},
                onWishlist = onNavigateToWishlist,
                onAddressBook = {},
                onNotifications = onNavigateToNotifications,
                onAbout = onNavigateToAbout,
                onSupport = onNavigateToSupport,
                onPrivacy = onNavigateToPrivacy,
                onTerms = onNavigateToTerms,
            )
        }
    }
}

@Composable
fun AuthenticatedProfileScreen(
    authUser: AuthUser,
    profileViewModel: ProfileViewModel,
    authViewModel: AuthViewModel,
    themePreference: ThemePreference,
    onChangeTheme: (ThemePreference) -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToAddressBook: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToTerms: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
    var showEditDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        profileViewModel.messages.collect { onShowSnackbar(it) }
    }

    val loadedProfile = (profileState as? UiState.Success)?.data
    val displayName = loadedProfile?.displayName?.ifBlank { authUser.displayName } ?: authUser.displayName
    val email = loadedProfile?.email?.ifBlank { authUser.email.orEmpty() } ?: authUser.email.orEmpty()
    val phone = loadedProfile?.phone.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Spacer(modifier = Modifier.statusBarsPadding())
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!authUser.photoUrl.isNullOrBlank()) {
                        SmoothStoreImage(
                            model = authUser.photoUrl,
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            shape = CircleShape,
                            fallbackTitle = displayName,
                            modifier = Modifier.size(62.dp),
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(62.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(30.dp))
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        if (email.isNotBlank()) {
                            Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (phone.isNotBlank()) {
                            Text(phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }

                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("edit_profile_button"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                    }
                }
            }
        }

        item {
            ThemePreferenceCard(themePreference = themePreference, onChangeTheme = onChangeTheme)
        }

        item {
            AccountMenuCard(
                isSignedIn = true,
                onMyOrders = onNavigateToOrders,
                onWishlist = onNavigateToWishlist,
                onAddressBook = onNavigateToAddressBook,
                onNotifications = onNavigateToNotifications,
                onAbout = onNavigateToAbout,
                onSupport = onNavigateToSupport,
                onPrivacy = onNavigateToPrivacy,
                onTerms = onNavigateToTerms,
            )
        }

        item {
            OutlinedButton(
                onClick = { authViewModel.signOut(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialProfile = loadedProfile ?: CustomerProfile(
                userId = authUser.uid,
                displayName = displayName,
                email = email,
                phone = phone,
            ),
            onDismiss = { showEditDialog = false },
            onSave = { name, nextPhone, shopifyEmail, notifEnabled ->
                profileViewModel.updateProfile(name, nextPhone, shopifyEmail, notifEnabled)
                showEditDialog = false
            },
        )
    }
}

@Composable
private fun ThemePreferenceCard(
    themePreference: ThemePreference,
    onChangeTheme: (ThemePreference) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDarkActive = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> systemDark
    }

    GlassCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isDarkActive) "AMOLED Dark" else "Pure White Light",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val lightSelected = !isDarkActive
                    Surface(
                        shape = CircleShape,
                        color = if (lightSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        IconButton(
                            onClick = { onChangeTheme(ThemePreference.LIGHT) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("theme_sun_button"),
                        ) {
                            Icon(
                                imageVector = if (lightSelected) Icons.Filled.LightMode else Icons.Outlined.LightMode,
                                contentDescription = "Light mode",
                                tint = if (lightSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    val darkSelected = isDarkActive
                    Surface(
                        shape = CircleShape,
                        color = if (darkSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        IconButton(
                            onClick = { onChangeTheme(ThemePreference.DARK) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("theme_moon_button"),
                        ) {
                            Icon(
                                imageVector = if (darkSelected) Icons.Filled.DarkMode else Icons.Outlined.DarkMode,
                                contentDescription = "Dark mode",
                                tint = if (darkSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMenuCard(
    isSignedIn: Boolean,
    onMyOrders: () -> Unit,
    onWishlist: () -> Unit,
    onAddressBook: () -> Unit,
    onNotifications: () -> Unit,
    onAbout: () -> Unit,
    onSupport: () -> Unit,
    onPrivacy: () -> Unit,
    onTerms: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            if (isSignedIn) {
                ProfileRow(Icons.Outlined.ReceiptLong, "My Orders", onMyOrders, "menu_my_orders")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ProfileRow(Icons.Outlined.LocationOn, "Address Book (Pakistan)", onAddressBook, "menu_address_book")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            ProfileRow(Icons.Outlined.FavoriteBorder, "Wishlist", onWishlist, "menu_wishlist")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileRow(Icons.Outlined.Notifications, "Notifications & Alerts", onNotifications, "menu_notifications")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileRow(Icons.Outlined.Info, "About Dawood Designers", onAbout, "menu_about")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileRow(Icons.Outlined.SupportAgent, "Contact & Customer Support", onSupport, "menu_support")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileRow(Icons.Outlined.PrivacyTip, "Privacy Policy", onPrivacy, "menu_privacy")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileRow(Icons.Outlined.Description, "Terms & Conditions", onTerms, "menu_terms")
        }
    }
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileDialog(
    initialProfile: CustomerProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(initialProfile.displayName) }
    var phone by remember { mutableStateOf(initialProfile.phone) }
    var shopifyEmail by remember { mutableStateOf(initialProfile.shopifyCustomerEmail ?: initialProfile.email) }
    var notifEnabled by remember { mutableStateOf(initialProfile.notificationsEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Pakistan Mobile Number") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = shopifyEmail,
                    onValueChange = { shopifyEmail = it },
                    label = { Text("Checkout Email") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Order & Drop Alerts")
                    Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(name, phone, shopifyEmail.ifBlank { null }, notifEnabled)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
