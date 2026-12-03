package com.example.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.DawoodApplication
import com.example.R
import com.example.data.local.ThemePreference
import com.example.domain.model.NotificationType
import com.example.presentation.auth.AuthScreen
import com.example.presentation.auth.AuthViewModel
import com.example.presentation.cart.CartScreen
import com.example.presentation.cart.CartViewModel
import com.example.presentation.category.BrandsScreen
import com.example.presentation.category.CategoryViewModel
import com.example.presentation.category.ProductListingScreen
import com.example.presentation.checkout.CheckoutScreen
import com.example.presentation.checkout.CheckoutViewModel
import com.example.presentation.home.HomeScreen
import com.example.presentation.home.HomeViewModel
import com.example.presentation.info.AboutDawoodScreen
import com.example.presentation.info.CustomerSupportScreen
import com.example.presentation.info.PrivacyPolicyScreen
import com.example.presentation.info.TermsConditionsScreen
import com.example.presentation.notifications.NotificationsScreen
import com.example.presentation.orders.MyOrdersScreen
import com.example.presentation.orders.OrderDetailsScreen
import com.example.presentation.orders.OrderTrackingScreen
import com.example.presentation.orders.TrackOrderHubScreen
import com.example.presentation.product.ProductDetailsScreen
import com.example.presentation.product.ProductDetailsViewModel
import com.example.presentation.profile.AddressBookScreen
import com.example.presentation.profile.AuthenticatedProfileScreen
import com.example.presentation.profile.GuestAccountScreen
import com.example.presentation.profile.ProfileViewModel
import com.example.presentation.search.SearchScreen
import com.example.presentation.search.SearchViewModel
import com.example.presentation.splash.OnboardingScreen
import com.example.presentation.splash.SplashScreen
import com.example.presentation.wishlist.WishlistScreen
import com.example.presentation.wishlist.WishlistViewModel
import com.example.ui.theme.DawoodMotion
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object OnboardingRoute
@Serializable data object HomeRoute
@Serializable data object BrandsRoute
@Serializable data object WishlistRoute
@Serializable data object CartRoute
@Serializable data object AccountRoute
@Serializable data object SearchRoute
@Serializable data class ProductListingRoute(
    val collectionHandle: String = "",
    val collectionTitle: String = "Collections",
    val queryFilter: String = "",
    val brandName: String = "",
)
@Serializable data class ProductDetailsRoute(val productHandle: String)
@Serializable data object CheckoutRoute
@Serializable data object LoginRoute
@Serializable data object MyOrdersRoute
@Serializable data class OrderDetailsRoute(val orderId: String)
@Serializable data class OrderTrackingRoute(val orderId: String)
@Serializable data object NotificationsRoute
@Serializable data object TrackOrderHubRoute
@Serializable data object AddressBookRoute
@Serializable data object AboutRoute
@Serializable data object SupportRoute
@Serializable data object PrivacyRoute
@Serializable data object TermsRoute

private data class BottomTabItem<T : Any>(
    val route: T,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0,
)

@Composable
fun AppNavigation(
    themePreference: ThemePreference,
    isDarkTheme: Boolean,
    onChangeTheme: (ThemePreference) -> Unit,
    pendingNotificationDeepLink: Pair<NotificationType, String?>?,
    onConsumeNotificationDeepLink: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as DawoodApplication).container
    }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showSnackbar: (String) -> Unit = remember(snackbarHostState, scope) {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AuthViewModel(
                    authRepository = container.authRepository,
                    customerRepository = container.customerRepository,
                    wishlistRepository = container.wishlistRepository,
                )
            }
        }
    )

    val homeViewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    productRepository = container.productRepository,
                    cartRepository = container.cartRepository,
                    wishlistRepository = container.wishlistRepository,
                    reviewRepository = container.reviewRepository,
                    authRepository = container.authRepository,
                )
            }
        }
    )

    val categoryViewModel: CategoryViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                CategoryViewModel(
                    collectionRepository = container.collectionRepository,
                    productRepository = container.productRepository,
                    reviewRepository = container.reviewRepository,
                )
            }
        }
    )

    val searchViewModel: SearchViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SearchViewModel(
                    productRepository = container.productRepository,
                    reviewRepository = container.reviewRepository,
                )
            }
        }
    )

    val wishlistViewModel: WishlistViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                WishlistViewModel(
                    wishlistRepository = container.wishlistRepository,
                    productRepository = container.productRepository,
                    cartRepository = container.cartRepository,
                    authRepository = container.authRepository,
                )
            }
        }
    )

    val cartViewModel: CartViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CartViewModel(container.cartRepository) }
        }
    )

    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val wishlistHandles by homeViewModel.wishlistHandles.collectAsStateWithLifecycle()
    val cart by cartViewModel.cart.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        authViewModel.attemptStartupAutoSignIn(context)
    }

    val profileViewModel: ProfileViewModel? = currentUser?.let { user ->
        key(user.uid) {
            viewModel(
                key = "profile_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        ProfileViewModel(
                            currentUserId = user.uid,
                            customerRepository = container.customerRepository,
                            orderRepository = container.orderRepository,
                            notificationRepository = container.notificationRepository,
                        )
                    }
                },
            )
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isPastIntro = currentDestination != null &&
        !currentDestination.hasRoute(SplashRoute::class) &&
        !currentDestination.hasRoute(OnboardingRoute::class)

    LaunchedEffect(pendingNotificationDeepLink, isPastIntro, currentUser) {
        val deepLink = pendingNotificationDeepLink ?: return@LaunchedEffect
        if (!isPastIntro) return@LaunchedEffect
        val (type, targetId) = deepLink
        when (type) {
            NotificationType.ORDER -> {
                if (currentUser != null && !targetId.isNullOrBlank()) {
                    navController.navigate(OrderDetailsRoute(targetId))
                } else if (currentUser != null) {
                    navController.navigate(MyOrdersRoute)
                } else {
                    navController.navigate(NotificationsRoute)
                }
            }
            NotificationType.PRODUCT -> {
                if (!targetId.isNullOrBlank()) {
                    navController.navigate(ProductDetailsRoute(targetId))
                } else {
                    navController.navigate(NotificationsRoute)
                }
            }
            NotificationType.COLLECTION, NotificationType.PROMO -> {
                navController.navigate(
                    ProductListingRoute(
                        collectionHandle = targetId.orEmpty(),
                        collectionTitle = "Featured Collection",
                    )
                )
            }
        }
        onConsumeNotificationDeepLink()
    }

    // 5-Tab Floating Bottom Navigation: Home, Brands, Wishlist, Bag, Account
    val topLevelTabs = remember(cart.totalQuantity) {
        listOf(
            BottomTabItem(HomeRoute, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
            BottomTabItem(BrandsRoute, R.string.nav_brands, Icons.Filled.Storefront, Icons.Outlined.Storefront, "tab_brands"),
            BottomTabItem(WishlistRoute, R.string.nav_wishlist, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "tab_wishlist"),
            BottomTabItem(CartRoute, R.string.nav_cart, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag, "tab_cart", cart.totalQuantity),
            BottomTabItem(AccountRoute, R.string.nav_account, Icons.Filled.Person, Icons.Outlined.PersonOutline, "tab_account"),
        )
    }

    val showBottomBar = currentDestination != null && topLevelTabs.any { tab ->
        currentDestination.hasRoute(tab.route::class)
    }

    val navigateToTopTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navBarInsetsPadding = WindowInsets.navigationBars.asPaddingValues()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (showBottomBar) 88.dp else 0.dp),
            )
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = SplashRoute,
                enterTransition = {
                    fadeIn(DawoodMotion.standardTween()) + slideInHorizontally(
                        animationSpec = DawoodMotion.standardTween(),
                        initialOffsetX = { it / 14 },
                    )
                },
                exitTransition = {
                    fadeOut(DawoodMotion.standardTween(200))
                },
                popEnterTransition = {
                    fadeIn(DawoodMotion.standardTween()) + slideInHorizontally(
                        animationSpec = DawoodMotion.standardTween(),
                        initialOffsetX = { -it / 16 },
                    )
                },
                popExitTransition = {
                    fadeOut(DawoodMotion.standardTween(200)) + slideOutHorizontally(
                        animationSpec = DawoodMotion.standardTween(220),
                        targetOffsetX = { it / 14 },
                    )
                },
            ) {
                composable<SplashRoute> {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(HomeRoute) {
                                popUpTo(SplashRoute) { inclusive = true }
                            }
                        }
                    )
                }

                composable<OnboardingRoute> {
                    OnboardingScreen(
                        onComplete = {
                            scope.launch {
                                container.localPreferencesStore.setOnboardingCompleted(true)
                                navController.navigate(HomeRoute) {
                                    popUpTo(OnboardingRoute) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable<HomeRoute> {
                    HomeScreen(
                        viewModel = homeViewModel,
                        currentUserId = currentUser?.uid,
                        onNavigateToSearch = { navController.navigate(SearchRoute) },
                        onNavigateToBrands = { navigateToTopTab(BrandsRoute) },
                        onNavigateToWishlist = { navigateToTopTab(WishlistRoute) },
                        onNavigateToTrackOrder = { navController.navigate(TrackOrderHubRoute) },
                        onNavigateToCart = { navigateToTopTab(CartRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                        onNavigateToProduct = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onNavigateToBrand = { brandName ->
                            navController.navigate(
                                ProductListingRoute(
                                    collectionHandle = "",
                                    collectionTitle = brandName,
                                    brandName = brandName,
                                )
                            )
                        },
                        onNavigateToCollection = { handle, title ->
                            navController.navigate(ProductListingRoute(handle, title))
                        },
                        onShowSnackbar = showSnackbar,
                        contentPadding = navBarInsetsPadding,
                    )
                }

                composable<BrandsRoute> {
                    BrandsScreen(
                        cartQuantity = cart.totalQuantity,
                        showBackButton = false,
                        onBack = { navController.popBackStack() },
                        onBrandClick = { brandName ->
                            navController.navigate(
                                ProductListingRoute(
                                    collectionHandle = "",
                                    collectionTitle = brandName,
                                    brandName = brandName,
                                )
                            )
                        },
                        onSearchClick = { navController.navigate(SearchRoute) },
                        onCartClick = { navigateToTopTab(CartRoute) },
                        contentPadding = navBarInsetsPadding,
                    )
                }

                composable<WishlistRoute> {
                    WishlistScreen(
                        viewModel = wishlistViewModel,
                        isSignedIn = currentUser != null,
                        cartQuantity = cart.totalQuantity,
                        onNavigateToProduct = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onNavigateToHome = { navigateToTopTab(HomeRoute) },
                        onNavigateToCart = { navigateToTopTab(CartRoute) },
                        onNavigateToSignIn = { navController.navigate(LoginRoute) },
                        onShowSnackbar = showSnackbar,
                        contentPadding = navBarInsetsPadding,
                    )
                }

                composable<CartRoute> {
                    CartScreen(
                        viewModel = cartViewModel,
                        isTopLevelTab = true,
                        contentPadding = navBarInsetsPadding,
                        onBack = { navController.popBackStack() },
                        onContinueShopping = { navigateToTopTab(HomeRoute) },
                        onOpenWishlist = { navigateToTopTab(WishlistRoute) },
                        onProceedToCheckout = { navController.navigate(CheckoutRoute) },
                        onNavigateToProduct = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onShowSnackbar = showSnackbar,
                    )
                }

                composable<AccountRoute> {
                    val user = currentUser
                    if (user != null && profileViewModel != null) {
                        AuthenticatedProfileScreen(
                            authUser = user,
                            profileViewModel = profileViewModel,
                            authViewModel = authViewModel,
                            themePreference = themePreference,
                            onChangeTheme = onChangeTheme,
                            onNavigateToOrders = { navController.navigate(MyOrdersRoute) },
                            onNavigateToWishlist = { navigateToTopTab(WishlistRoute) },
                            onNavigateToAddressBook = { navController.navigate(AddressBookRoute) },
                            onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                            onNavigateToAbout = { navController.navigate(AboutRoute) },
                            onNavigateToSupport = { navController.navigate(SupportRoute) },
                            onNavigateToPrivacy = { navController.navigate(PrivacyRoute) },
                            onNavigateToTerms = { navController.navigate(TermsRoute) },
                            onShowSnackbar = showSnackbar,
                            contentPadding = navBarInsetsPadding,
                        )
                    } else {
                        GuestAccountScreen(
                            authViewModel = authViewModel,
                            themePreference = themePreference,
                            onChangeTheme = onChangeTheme,
                            onNavigateToSignIn = { navController.navigate(LoginRoute) },
                            onNavigateToWishlist = { navigateToTopTab(WishlistRoute) },
                            onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                            onNavigateToAbout = { navController.navigate(AboutRoute) },
                            onNavigateToSupport = { navController.navigate(SupportRoute) },
                            onNavigateToPrivacy = { navController.navigate(PrivacyRoute) },
                            onNavigateToTerms = { navController.navigate(TermsRoute) },
                            contentPadding = navBarInsetsPadding,
                        )
                    }
                }

                composable<SearchRoute> {
                    SearchScreen(
                        viewModel = searchViewModel,
                        wishlistHandles = wishlistHandles,
                        cartQuantity = cart.totalQuantity,
                        showBackButton = true,
                        onBack = { navController.popBackStack() },
                        onNavigateToCart = { navigateToTopTab(CartRoute) },
                        onProductClick = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onToggleWishlist = { product -> homeViewModel.toggleWishlist(currentUser?.uid, product) },
                        contentPadding = navBarInsetsPadding,
                    )
                }

                composable<ProductListingRoute> { entry ->
                    val route = entry.toRoute<ProductListingRoute>()
                    ProductListingScreen(
                        collectionHandle = route.collectionHandle,
                        collectionTitle = route.collectionTitle,
                        queryFilter = route.queryFilter,
                        brandName = route.brandName,
                        viewModel = categoryViewModel,
                        wishlistHandles = wishlistHandles,
                        cartQuantity = cart.totalQuantity,
                        onBack = { navController.popBackStack() },
                        onSearchClick = { navController.navigate(SearchRoute) },
                        onCartClick = { navigateToTopTab(CartRoute) },
                        onProductClick = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onToggleWishlist = { product -> homeViewModel.toggleWishlist(currentUser?.uid, product) },
                        onQuickAddToCart = { product -> homeViewModel.quickAddToCart(product) },
                    )
                }

                composable<ProductDetailsRoute> { entry ->
                    val route = entry.toRoute<ProductDetailsRoute>()
                    val productVm: ProductDetailsViewModel = viewModel(
                        key = "product_${route.productHandle}",
                        factory = viewModelFactory {
                            initializer {
                                ProductDetailsViewModel(
                                    productRepository = container.productRepository,
                                    cartRepository = container.cartRepository,
                                    wishlistRepository = container.wishlistRepository,
                                    reviewRepository = container.reviewRepository,
                                )
                            }
                        },
                    )
                    ProductDetailsScreen(
                        productHandle = route.productHandle,
                        viewModel = productVm,
                        currentUserId = currentUser?.uid,
                        wishlistHandles = wishlistHandles,
                        onBack = { navController.popBackStack() },
                        onNavigateToProduct = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onNavigateToCart = { navigateToTopTab(CartRoute) },
                        onNavigateToCheckout = { navController.navigate(CheckoutRoute) },
                        onNavigateToSignIn = { navController.navigate(LoginRoute) },
                        onShowSnackbar = showSnackbar,
                    )
                }

                composable<CheckoutRoute> {
                    val checkoutVm: CheckoutViewModel = viewModel(
                        key = "checkout_${currentUser?.uid ?: "guest"}",
                        factory = viewModelFactory {
                            initializer {
                                CheckoutViewModel(
                                    cartRepository = container.cartRepository,
                                    orderRepository = container.orderRepository,
                                    customerRepository = container.customerRepository,
                                    authRepository = container.authRepository,
                                )
                            }
                        },
                    )
                    CheckoutScreen(
                        viewModel = checkoutVm,
                        isSignedIn = currentUser != null,
                        onBack = { navController.popBackStack() },
                        onContinueShopping = {
                            navController.navigate(HomeRoute) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToSignIn = { navController.navigate(LoginRoute) },
                        onShowSnackbar = showSnackbar,
                    )
                }

                composable<LoginRoute> {
                    AuthScreen(
                        authViewModel = authViewModel,
                        showBackButton = true,
                        onBack = { navController.popBackStack() },
                        onAuthSuccess = { navController.popBackStack() },
                        onContinueAsGuest = { navController.popBackStack() },
                    )
                }

                composable<MyOrdersRoute> {
                    if (profileViewModel != null) {
                        MyOrdersScreen(
                            profileViewModel = profileViewModel,
                            onBack = { navController.popBackStack() },
                            onOrderClick = { orderId -> navController.navigate(OrderDetailsRoute(orderId)) },
                            onStartShopping = { navigateToTopTab(HomeRoute) },
                        )
                    } else {
                        AuthScreen(
                            authViewModel = authViewModel,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onContinueAsGuest = { navController.popBackStack() },
                        )
                    }
                }

                composable<OrderDetailsRoute> { entry ->
                    val route = entry.toRoute<OrderDetailsRoute>()
                    if (profileViewModel != null) {
                        OrderDetailsScreen(
                            orderId = route.orderId,
                            profileViewModel = profileViewModel,
                            onBack = { navController.popBackStack() },
                            onTrackOrder = { id -> navController.navigate(OrderTrackingRoute(id)) },
                        )
                    } else {
                        AuthScreen(
                            authViewModel = authViewModel,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onContinueAsGuest = { navController.popBackStack() },
                        )
                    }
                }

                composable<OrderTrackingRoute> { entry ->
                    val route = entry.toRoute<OrderTrackingRoute>()
                    if (profileViewModel != null) {
                        OrderTrackingScreen(
                            orderId = route.orderId,
                            profileViewModel = profileViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    } else {
                        AuthScreen(
                            authViewModel = authViewModel,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onContinueAsGuest = { navController.popBackStack() },
                        )
                    }
                }

                composable<NotificationsRoute> {
                    NotificationsScreen(
                        currentUserId = currentUser?.uid,
                        notificationRepository = container.notificationRepository,
                        localPreferencesStore = container.localPreferencesStore,
                        onBack = { navController.popBackStack() },
                        onNavigateToOrder = { orderId ->
                            if (currentUser != null) {
                                navController.navigate(OrderDetailsRoute(orderId))
                            } else {
                                showSnackbar("Sign in to view synced order details.")
                            }
                        },
                        onNavigateToProduct = { handle -> navController.navigate(ProductDetailsRoute(handle)) },
                        onNavigateToCollection = { handle ->
                            navController.navigate(ProductListingRoute(handle, "Featured Collection"))
                        },
                    )
                }

                composable<TrackOrderHubRoute> {
                    TrackOrderHubScreen(
                        currentUserId = currentUser?.uid,
                        orderRepository = container.orderRepository,
                        onBack = { navController.popBackStack() },
                        onStartShopping = { navigateToTopTab(HomeRoute) },
                        onSignIn = { navController.navigate(LoginRoute) },
                    )
                }

                composable<AddressBookRoute> {
                    if (profileViewModel != null) {
                        AddressBookScreen(
                            profileViewModel = profileViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    } else {
                        AuthScreen(
                            authViewModel = authViewModel,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onContinueAsGuest = { navController.popBackStack() },
                        )
                    }
                }

                composable<AboutRoute> {
                    AboutDawoodScreen(onBack = { navController.popBackStack() })
                }
                composable<SupportRoute> {
                    CustomerSupportScreen(onBack = { navController.popBackStack() })
                }
                composable<PrivacyRoute> {
                    PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                }
                composable<TermsRoute> {
                    TermsConditionsScreen(onBack = { navController.popBackStack() })
                }
            }

            if (showBottomBar) {
                FloatingBottomCapsuleBar(
                    tabs = topLevelTabs,
                    isSelected = { tab -> currentDestination?.hasRoute(tab.route::class) == true },
                    onSelectTab = { tab -> navigateToTopTab(tab.route) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomCapsuleBar(
    tabs: List<BottomTabItem<out Any>>,
    isSelected: (BottomTabItem<out Any>) -> Boolean,
    onSelectTab: (BottomTabItem<out Any>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = isSelected(tab)
                val labelText = stringResource(tab.labelRes)
                val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                val pillShape = RoundedCornerShape(24.dp)
                val pillBg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = DawoodMotion.standardTween(240),
                    label = "tab_bg",
                )

                Box(
                    modifier = Modifier
                        .weight(if (selected) 1.55f else 1f)
                        .height(48.dp)
                        .animateContentSize(animationSpec = DawoodMotion.standardTween(240))
                        .clip(pillShape)
                        .background(color = pillBg, shape = pillShape)
                        .clickable { onSelectTab(tab) }
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (tab.badgeCount > 0 && !selected) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ) {
                                        Text(tab.badgeCount.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = labelText,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = labelText,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (selected) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
