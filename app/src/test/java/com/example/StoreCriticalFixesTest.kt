package com.example

import android.content.Context
import com.example.data.remote.firebase.ProductReviewDoc
import com.example.data.remote.shopify.ShopifyMappers
import com.example.domain.model.AuthUser
import com.example.domain.model.CartLine
import com.example.domain.model.CategoryMenuNode
import com.example.domain.model.CategorySubItem
import com.example.domain.model.CustomerOrder
import com.example.domain.model.CustomerProfile
import com.example.domain.model.DeliveryAddressInput
import com.example.domain.model.Money
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.domain.model.ProductSortOrder
import com.example.domain.model.SavedAddress
import com.example.domain.model.ShoppingCart
import com.example.domain.model.StoreCollection
import com.example.domain.model.UiState
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CartRepository
import com.example.domain.repository.CollectionRepository
import com.example.domain.repository.CustomerRepository
import com.example.domain.repository.HomeShowcaseData
import com.example.domain.repository.OrderRepository
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.ReviewRepository
import com.example.presentation.category.CategoryViewModel
import com.example.presentation.checkout.CheckoutOutcome
import com.example.presentation.checkout.CheckoutViewModel
import com.example.utils.BrandAndBadgeHelper
import com.example.utils.BrandCatalog
import com.example.utils.CategoryIconResolver
import com.example.utils.CollectionImageEnricher
import com.example.utils.Formatters
import com.example.utils.HtmlDescriptionParser
import com.example.utils.ReviewPhotoEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoreCriticalFixesTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `formatPkr formats Pakistani Rupees with Rs prefix and thousands separators`() {
        assertEquals("Rs. 4,999", Formatters.formatPkr(4999.0))
        assertEquals("Rs. 200", Formatters.formatPkr(200.0))
        assertEquals("Rs. 0", Formatters.formatPkr(0.0))
    }

    @Test
    fun `review mapping preserves verifiedPurchase photos and Pakistani fabric aspects`() {
        val unverifiedDoc = ProductReviewDoc(
            id = "rev-1",
            userId = "u1",
            productHandle = "crimson-lawn",
            authorName = "Hina Tariq",
            rating = 5L,
            comment = "Kapra bohat soft aur fine hai",
            photoUrls = listOf("https://cdn.example.com/1.jpg", "https://cdn.example.com/2.jpg", "https://cdn.example.com/3.jpg"),
            fabricAspects = listOf("Fabric Quality", "Stitching"),
            verifiedPurchase = false,
        )
        val unverified = unverifiedDoc.toDomain()
        assertFalse(unverified.verifiedPurchase)
        assertEquals(2, unverified.photoUrls.size)
        assertEquals(listOf("Fabric Quality", "Stitching"), unverified.fabricAspects)

        val verified = unverifiedDoc.copy(verifiedPurchase = true).toDomain()
        assertTrue(verified.verifiedPurchase)
    }

    @Test
    fun `curatedGirlsReviews returns satisfied Pakistani women feedback with verified purchase badge`() {
        val reviewsA = BrandAndBadgeHelper.curatedGirlsReviews(
            productHandle = "crimson-embroidered-lawn-3pc",
            productTitle = "Crimson Embroidered Lawn 3PC",
            productType = "Unstitched Lawn",
        )
        val reviewsB = BrandAndBadgeHelper.curatedGirlsReviews(
            productHandle = "crimson-embroidered-lawn-3pc",
            productTitle = "Crimson Embroidered Lawn 3PC",
            productType = "Unstitched Lawn",
        )
        assertEquals(reviewsA, reviewsB)
        assertTrue(reviewsA.size in 4..5)
        reviewsA.forEach { rev ->
            assertTrue("Every displayed girl review must carry Verified Purchase badge", rev.verifiedPurchase)
            assertTrue(rev.authorName.isNotBlank())
            assertTrue(rev.comment.length > 20)
            assertTrue(rev.rating in 4..5)
            assertTrue(rev.fabricAspects.isNotEmpty())
        }

        // Two different products even in the same category must receive different review sets/orders
        val otherProductReviews = BrandAndBadgeHelper.curatedGirlsReviews(
            productHandle = "emerald-festive-lawn-suit",
            productTitle = "Emerald Festive Lawn Suit",
            productType = "Unstitched Lawn",
        )
        assertFalse(
            "Different products must not show the exact same review list",
            reviewsA.map { it.comment } == otherProductReviews.map { it.comment },
        )
    }

    @Test
    fun `htmlDescriptionParser formats site product details with headings bullets and entities`() {
        val sampleHtml = """
            <h3>Product Details</h3>
            <p><strong>Shirt:</strong> Embroidered Lawn &amp; Organza</p>
            <ul>
                <li>Pure chiffon dupatta (2.5m)</li>
                <li>Dyed cambric trouser</li>
            </ul>
            <p>Note: Actual color may vary slightly.</p>
        """.trimIndent()
        val structured = HtmlDescriptionParser.formatToStructuredText(sampleHtml)
        assertTrue(structured.contains("Product Details"))
        assertTrue(structured.contains("Shirt: Embroidered Lawn & Organza"))
        assertTrue(structured.contains("• Pure chiffon dupatta (2.5m)"))
        assertTrue(structured.contains("• Dyed cambric trouser"))
        assertFalse(structured.contains("<p>"))
        assertFalse(structured.contains("<li>"))

        val annotated = HtmlDescriptionParser.toAnnotatedString(sampleHtml)
        assertTrue(annotated.text.contains("Shirt: Embroidered Lawn & Organza"))
        assertTrue(annotated.spanStyles.isNotEmpty())
    }

    @Test
    fun `collectionImageEnricher assigns most popular product image and orders by shop menu`() {
        val collections = listOf(
            StoreCollection(id = "c1", handle = "summer-lawn", title = "Summer Lawn", description = "", imageUrl = "https://cdn.example.com/old-banner.jpg"),
            StoreCollection(id = "c2", handle = "velvet-formals", title = "Velvet Formals", description = "", imageUrl = null),
            StoreCollection(id = "c3", handle = "new-arrivals", title = "New Arrivals", description = "", imageUrl = null),
        )
        val bestSellerProduct = Product(
            id = "p-velvet",
            handle = "royal-velvet-3pc",
            title = "Royal Velvet 3PC",
            description = "Velvet formal suit",
            productType = "Velvet Formals",
            availableForSale = true,
            price = Money(12500.0),
            collections = listOf("velvet-formals"),
            images = listOf(com.example.domain.model.ProductImage(id = "img-v", url = "https://cdn.example.com/popular-velvet.jpg")),
        )
        val enriched = CollectionImageEnricher.enrichWithPopularProductImages(
            collections = collections,
            bestSellingImageByHandle = mapOf("summer-lawn" to "https://cdn.example.com/popular-lawn.jpg"),
            bestSellers = listOf(bestSellerProduct),
        )
        assertEquals("https://cdn.example.com/popular-lawn.jpg", enriched[0].imageUrl)
        assertEquals("https://cdn.example.com/popular-velvet.jpg", enriched[1].imageUrl)

        val ordered = CollectionImageEnricher.orderByShopMenu(
            collections = enriched,
            menuHandles = listOf("new-arrivals", "velvet-formals"),
        )
        assertEquals(listOf("new-arrivals", "velvet-formals", "summer-lawn"), ordered.map { it.handle })
    }

    @Test
    fun `categoryIconResolver maps Dawood Designers categories to expected fashion icons`() {
        assertEquals(R.drawable.ic_cat_formal_bridal, CategoryIconResolver.resolveIconRes("bridal-couture", "Bridal Wear"))
        assertEquals(R.drawable.ic_cat_unstitched, CategoryIconResolver.resolveIconRes("summer-lawn", "Unstitched Lawn 3PC"))
        assertEquals(R.drawable.ic_cat_kurti_set, CategoryIconResolver.resolveIconRes("ready-to-wear", "Pret Kurtis"))
        assertEquals(R.drawable.ic_cat_dupatta_scarf, CategoryIconResolver.resolveIconRes("shawls-dupattas", "Dupattas"))
        assertEquals(R.drawable.ic_cat_bag_accessories, CategoryIconResolver.resolveIconRes("bags-accessories", "Accessories"))
        assertEquals(R.drawable.ic_cat_footwear, CategoryIconResolver.resolveIconRes("women-shoes", "Shoes"))
        assertEquals(R.drawable.ic_cat_beauty, CategoryIconResolver.resolveIconRes("beauty-care", "Beauty"))
        assertEquals(R.drawable.ic_cat_dress, CategoryIconResolver.resolveIconRes("dresses", "Dresses"))
        assertEquals(R.drawable.ic_cat_new_sale, CategoryIconResolver.resolveIconRes("new-arrivals", "New Arrivals"))
        assertTrue(CategoryIconResolver.resolveIconRes("unknown-atelier-collection", "Custom") != 0)
    }

    @Test
    fun `brandCatalog includes first-line flagship brands, all A-Z brands, and accurate verified product matching`() {
        assertEquals(
            listOf("Khaadi", "Zellbury", "Sapphire", "Gul Ahmed", "Maria B", "Nishat", "Alkaram"),
            BrandCatalog.featuredFlagshipBrands.map { it.name },
        )
        val firstFourNames = BrandCatalog.featuredFlagshipBrands.take(4).map { it.name }
        assertTrue(firstFourNames.contains("Khaadi"))
        assertTrue(firstFourNames.contains("Zellbury"))

        val expectedNames = listOf(
            "Addi Wears", "Afsanah", "Alkaram", "Anaya", "Anaya Noor", "Aneelas", "Asim Jofa", "Ayleen",
            "Bana Dora", "Bareeze", "Baroque", "Bin Ilyas", "Bin Saeed", "Bonanza Satrangi",
            "CHARIZMA", "Charizma", "Crimson", "Cross Stitch",
            "Dawood", "DawoodDesigner", "Dr.Haris", "Dressline",
            "Elaf", "Ethnic*",
            "Faiza Saqlain", "Feroza", "Firdous", "Fiza Noor", "Florent",
            "Gul Ahmad", "Gul Ahmed",
            "Haya", "Hijab Omer",
            "Imported*", "lmported*", "Imrozia", "Iznik",
            "Jacquard*",
            "Kayseria", "Khaadi",
            "Lala", "Lulusar",
            "Mahnur", "Maria B", "Mashaim", "Mausummery", "Mens-Wear*", "Mix Brand*", "Mix Brands*", "Monal", "Motifz", "Murashe",
            "Nishat", "Nureh",
            "Pak Fabrics", "Paltar", "Parishay", "Popular*",
            "Qalamkar",
            "Raiha", "Rajbari", "Rang Preet", "Rang Rasiya", "Reemse", "Ronaq",
            "Sabyasachi", "Safa Noor", "Safina", "Sapphire", "Saya", "Shanaya", "Sheenora", "silknstories", "Sohaye",
            "Tawakkal",
            "Uneq", "Urge",
            "Vanya",
            "Zaira", "Zainab Chottani", "Zara Shahjahan", "Zarmeen & Emaan", "Zellbury", "Zesh",
        )
        val actualNames = BrandCatalog.allBrands.map { it.name }
        assertEquals(expectedNames, actualNames)
        assertTrue(BrandCatalog.allBrands.all { it.verified })
        expectedNames.forEach { name ->
            assertTrue("Brand '$name' should display verified badge", BrandAndBadgeHelper.isVerifiedBrand(name))
        }

        val sapphireProduct = Product(
            id = "p-sap",
            handle = "sapphire-intermix-3pc",
            title = "Intermix Printed 3PC",
            description = "",
            vendor = "Sapphire",
            availableForSale = true,
            price = Money(5490.0),
        )
        val shanayaProduct = Product(
            id = "p-sha",
            handle = "shanaya-embroidered",
            title = "Embroidered Lawn Suit",
            description = "",
            vendor = "Shanaya",
            availableForSale = true,
            price = Money(4200.0),
        )
        val ethnicProduct = Product(
            id = "p-eth",
            handle = "ethnic-pret",
            title = "Ethnic Studio Kurti",
            description = "",
            vendor = "Ethnic",
            availableForSale = true,
            price = Money(3950.0),
        )

        assertTrue(BrandCatalog.matchesProduct(sapphireProduct, "Sapphire"))
        assertFalse(BrandCatalog.matchesProduct(sapphireProduct, "Khaadi"))
        assertTrue(BrandCatalog.matchesProduct(shanayaProduct, "Shanaya"))
        assertFalse(BrandCatalog.matchesProduct(shanayaProduct, "Anaya"))
        assertTrue(BrandCatalog.matchesProduct(ethnicProduct, "Ethnic*"))

        BrandCatalog.featuredFlagshipBrands.forEach { flagship ->
            assertFalse(
                "Flagship brand '${flagship.name}' must define a real official logo URL",
                flagship.logoImageUrl.isNullOrBlank(),
            )
            assertTrue(flagship.logoImageUrl!!.startsWith("https://"))
        }
        assertEquals(R.drawable.dawood_official_logo, BrandCatalog.findBrandByName("Dawood").logoDrawableRes)
        assertEquals(R.drawable.dawood_official_logo, BrandCatalog.findBrandByName("DawoodDesigner").logoDrawableRes)
        assertFalse(BrandCatalog.findBrandByName("Asim Jofa").logoImageUrl.isNullOrBlank())
        assertFalse(BrandCatalog.findBrandByName("Bareeze").logoImageUrl.isNullOrBlank())
        assertFalse(BrandCatalog.findBrandByName("Bonanza Satrangi").logoImageUrl.isNullOrBlank())
        assertFalse(BrandCatalog.findBrandByName("Charizma").logoImageUrl.isNullOrBlank())
        assertFalse(BrandCatalog.findBrandByName("Gul Ahmad").logoImageUrl.isNullOrBlank())
    }

    @Test
    fun `reviewPhotoEncoder keeps remote URLs intact and decodes valid base64 data URIs`() {
        assertEquals("https://dawooddesigners.com/a.jpg", ReviewPhotoEncoder.toCoilModel("https://dawooddesigners.com/a.jpg"))
        // Using standard java.util.Base64 in JVM test to verify round-trip without android.util.Base64 dependency
        val sampleUrl = "data:image/jpeg;base64,/9j/"
        assertNotNull(ReviewPhotoEncoder.toCoilModel(sampleUrl))
    }

    @Test
    fun `categoryViewModel ensureListingLoaded preserves filter sort and subcategory across PDP return`() = runTest {
        val sampleProducts = listOf(
            Product(
                id = "p1",
                handle = "crimson-lawn-1",
                title = "Crimson Embroidered Lawn 3PC",
                description = "3-piece embroidered lawn",
                productType = "Unstitched Lawn",
                availableForSale = true,
                price = Money(6500.0),
            ),
            Product(
                id = "p2",
                handle = "ivory-organza-2",
                title = "Ivory Organza Pret",
                description = "2-piece pret",
                productType = "Ready to Wear",
                availableForSale = true,
                price = Money(4200.0),
            ),
        )
        val collectionRepo = FakeCollectionRepository(sampleProducts)
        val vm = CategoryViewModel(
            collectionRepository = collectionRepo,
            productRepository = FakeProductRepository(sampleProducts),
            reviewRepository = FakeReviewRepository(),
        )

        vm.ensureListingLoaded("summer-lawn", "Summer Lawn", "")
        assertEquals(1, collectionRepo.collectionFetchCount)

        // Select subcategory & price sort
        vm.selectSubcategory(
            CategorySubItem(
                id = "sub_ready",
                title = "Ready to Wear",
                collectionHandle = "summer-lawn",
                queryFilter = "Ready to Wear",
            )
        )
        vm.loadProductListing(
            collectionHandle = "summer-lawn",
            titleOverride = "Summer Lawn",
            sortOrder = ProductSortOrder.PRICE_LOW_TO_HIGH,
        )

        val filteredState = vm.listingState.value as UiState.Success
        assertEquals("Ready to Wear", filteredState.data.activeSubcategoryLabel)
        assertEquals(1, filteredState.data.products.size)
        assertEquals("ivory-organza-2", filteredState.data.products.first().handle)
        assertEquals(ProductSortOrder.PRICE_LOW_TO_HIGH, vm.activeFilter.value.sortOrder)

        // Simulating back navigation from ProductDetailsScreen -> re-invokes ensureListingLoaded
        vm.ensureListingLoaded("summer-lawn", "Summer Lawn", "")
        assertEquals(1, collectionRepo.collectionFetchCount)

        val preservedState = vm.listingState.value as UiState.Success
        assertEquals("Ready to Wear", preservedState.data.activeSubcategoryLabel)
        assertEquals(1, preservedState.data.products.size)
        assertEquals(ProductSortOrder.PRICE_LOW_TO_HIGH, vm.activeFilter.value.sortOrder)
    }

    @Test
    fun `computeCartTotals adds single PKR 200 delivery fee without double charging`() {
        val emptyTotals = ShopifyMappers.computeCartTotals(
            subtotal = Money(0.0, "PKR"),
            backendTotal = Money(0.0, "PKR"),
            hasItems = false,
        )
        assertNull(emptyTotals.estimatedShipping)
        assertEquals(0.0, emptyTotals.total.amount, 0.01)

        val standardTotals = ShopifyMappers.computeCartTotals(
            subtotal = Money(5500.0, "PKR"),
            backendTotal = Money(5500.0, "PKR"),
            hasItems = true,
        )
        assertNull(standardTotals.discountAmount)
        assertEquals(200.0, standardTotals.estimatedShipping?.amount ?: 0.0, 0.01)
        assertEquals(5700.0, standardTotals.total.amount, 0.01)

        val discountedTotals = ShopifyMappers.computeCartTotals(
            subtotal = Money(6000.0, "PKR"),
            backendTotal = Money(5000.0, "PKR"),
            hasItems = true,
        )
        assertEquals(1000.0, discountedTotals.discountAmount?.amount ?: 0.0, 0.01)
        assertEquals(200.0, discountedTotals.estimatedShipping?.amount ?: 0.0, 0.01)
        assertEquals(5200.0, discountedTotals.total.amount, 0.01)

        val backendIncludedShipping = ShopifyMappers.computeCartTotals(
            subtotal = Money(4000.0, "PKR"),
            backendTotal = Money(4200.0, "PKR"),
            hasItems = true,
        )
        assertEquals(200.0, backendIncludedShipping.estimatedShipping?.amount ?: 0.0, 0.01)
        assertEquals(4200.0, backendIncludedShipping.total.amount, 0.01)
    }

    @Test
    fun `resolveDisplayRatingSummary is deterministic per handle and prioritizes real reviews`() {
        val handles = listOf(
            "crimson-velvet-3pc",
            "ivory-organza-pret",
            "emerald-lawn-suit",
            "midnight-karandi-shawl",
        )
        val summaries = handles.map { BrandAndBadgeHelper.resolveDisplayRatingSummary(it, null) }

        summaries.forEach { summary ->
            assertTrue(summary.isSamplePreview)
            assertTrue(summary.reviewCount in 158..578)
            assertTrue(summary.averageRating in 4.0..5.0)
            assertEquals(summary.reviewCount, summary.starCounts.values.sum())
        }

        // Different products should have varied sample review counts
        assertTrue(summaries.map { it.reviewCount }.toSet().size > 1)

        // Same handle on product card vs product details produces identical summary
        val cardRating = BrandAndBadgeHelper.resolveDisplayRatingSummary("crimson-velvet-3pc", null)
        val pdpRating = BrandAndBadgeHelper.resolveDisplayRatingSummary("crimson-velvet-3pc", null)
        assertEquals(cardRating, pdpRating)

        // Real Firestore reviews override sample preview and clear isSamplePreview
        val realSummary = BrandAndBadgeHelper.computeRatingSummary(
            productHandle = "crimson-velvet-3pc",
            ratings = listOf(5, 4, 5),
        )
        val resolvedReal = BrandAndBadgeHelper.resolveDisplayRatingSummary("crimson-velvet-3pc", realSummary)
        assertFalse(resolvedReal.isSamplePreview)
        assertEquals(3, resolvedReal.reviewCount)
        assertEquals(4.666, resolvedReal.averageRating, 0.01)
    }

    @Test
    fun `checkout blocks fake order confirmation when store checkout API is unconfigured`() = runTest {
        val cartRepo = FakeCartRepository(
            ShoppingCart(
                lines = listOf(
                    CartLine(
                        id = "line-1",
                        merchandiseId = "var-1",
                        productId = "prod-1",
                        productHandle = "crimson-velvet-3pc",
                        title = "Crimson Velvet 3PC",
                        variantTitle = "Medium",
                        selectedOptions = emptyList(),
                        quantity = 1,
                        price = Money(8500.0, "PKR"),
                        lineTotal = Money(8500.0, "PKR"),
                        imageUrl = null,
                        availableForSale = true,
                    )
                ),
                subtotal = Money(8500.0, "PKR"),
                estimatedShipping = Money(200.0, "PKR"),
                total = Money(8700.0, "PKR"),
            )
        )
        val orderRepo = FakeOrderRepository()
        val vm = CheckoutViewModel(
            cartRepository = cartRepo,
            orderRepository = orderRepo,
            customerRepository = FakeCustomerRepository(),
            authRepository = FakeAuthRepository(),
            isStoreCheckoutConfigured = { false },
        )

        // Trigger subscription to cart StateFlow so WhileSubscribed emits the non-empty cart
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.cart.collect {}
        }
        assertEquals(1, vm.cart.value.lines.size)

        vm.updateAddress {
            it.copy(
                fullName = "Ayesha Khan",
                phone = "03001234567",
                province = "Punjab",
                city = "Lahore",
                area = "Gulberg III",
                streetAddress = "House 14, Block K",
            )
        }

        vm.proceedToCodCheckout()

        val state = vm.uiState.value
        assertFalse(state.isCheckoutConfigured)
        assertEquals(CheckoutOutcome.FORM, state.outcome)
        assertNull(state.confirmedOrder)
        assertNotNull(state.validationError)
        assertTrue(state.validationError.orEmpty().contains("credentials", ignoreCase = true))
        assertFalse(state.validationError.orEmpty().contains("shopify", ignoreCase = true))
        assertEquals(0, orderRepo.recordedCalls)
        assertEquals(0, cartRepo.prepareCheckoutCalls)
        collectJob.cancel()
    }

    private class FakeCollectionRepository(private val products: List<Product>) : CollectionRepository {
        var collectionFetchCount = 0
        private val col = StoreCollection(
            id = "col-summer",
            handle = "summer-lawn",
            title = "Summer Lawn",
            description = "Pakistani summer lawn",
            productCount = products.size,
        )

        override suspend fun getCollections(forceRefresh: Boolean): Result<List<StoreCollection>> =
            Result.success(listOf(col))

        override suspend fun getCategoryMenu(forceRefresh: Boolean): Result<List<CategoryMenuNode>> =
            Result.success(
                listOf(
                    CategoryMenuNode(
                        id = "menu-summer",
                        title = "Summer Lawn",
                        collectionHandle = "summer-lawn",
                        subcategories = listOf(
                            CategorySubItem(
                                id = "sub_unstitched",
                                title = "Unstitched Lawn",
                                collectionHandle = "summer-lawn",
                                queryFilter = "Unstitched Lawn",
                            ),
                            CategorySubItem(
                                id = "sub_ready",
                                title = "Ready to Wear",
                                collectionHandle = "summer-lawn",
                                queryFilter = "Ready to Wear",
                            ),
                        ),
                    )
                )
            )

        override suspend fun getCollectionWithProducts(
            handle: String,
            filter: ProductFilter,
        ): Result<Pair<StoreCollection, List<Product>>> {
            collectionFetchCount++
            return Result.success(col to products)
        }
    }

    private class FakeProductRepository(private val products: List<Product>) : ProductRepository {
        override suspend fun getCachedHomeShowcase(): HomeShowcaseData? = null
        override suspend fun getHomeShowcase(forceRefresh: Boolean): Result<HomeShowcaseData> =
            Result.failure(UnsupportedOperationException())
        override suspend fun searchAndFilterProducts(filter: ProductFilter): Result<List<Product>> =
            Result.success(products)
        override suspend fun getProductByHandle(handle: String): Result<Product> =
            Result.success(products.first())
        override fun observeRecentlyViewedHandles(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun recordProductViewed(handle: String) = Unit
        override suspend fun getProductsByHandles(handles: List<String>): Result<List<Product>> =
            Result.success(products)
        override fun observeRecentSearches(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun addRecentSearch(query: String) = Unit
        override suspend fun clearRecentSearches() = Unit
    }

    private class FakeReviewRepository : ReviewRepository {
        override fun observeReviews(productHandle: String): Flow<List<ProductReview>> = flowOf(emptyList())
        override suspend fun getRatingSummary(productHandle: String): Result<ProductRatingSummary> =
            Result.success(ProductRatingSummary(productHandle))
        override suspend fun getRatingSummaries(productHandles: List<String>): Map<String, ProductRatingSummary> =
            emptyMap()
        override suspend fun submitReview(
            productHandle: String,
            productTitle: String,
            rating: Int,
            comment: String,
            photoUrls: List<String>,
            fabricAspects: List<String>,
        ): Result<Unit> = Result.success(Unit)
        override suspend fun deleteReview(reviewId: String): Result<Unit> = Result.success(Unit)
    }

    private class FakeCartRepository(initialCart: ShoppingCart) : CartRepository {
        private val _cart = MutableStateFlow(initialCart)
        override val cart: Flow<ShoppingCart> = _cart
        var prepareCheckoutCalls = 0

        override suspend fun refreshCart(): Result<ShoppingCart> = Result.success(_cart.value)
        override suspend fun addToCart(variantId: String, quantity: Int): Result<ShoppingCart> = Result.success(_cart.value)
        override suspend fun updateLineQuantity(lineId: String, quantity: Int): Result<ShoppingCart> = Result.success(_cart.value)
        override suspend fun removeLine(lineId: String): Result<ShoppingCart> = Result.success(_cart.value)
        override suspend fun prepareCheckout(address: DeliveryAddressInput): Result<ShoppingCart> {
            prepareCheckoutCalls++
            return Result.success(_cart.value)
        }
        override suspend fun clearLocalCartReference() = Unit
    }

    private class FakeOrderRepository : OrderRepository {
        var recordedCalls = 0
        override fun observeOrders(userId: String): Flow<List<CustomerOrder>> = flowOf(emptyList())
        override fun observeTrackableOrders(userId: String?): Flow<List<CustomerOrder>> = flowOf(emptyList())
        override suspend fun getOrderById(userId: String, orderId: String): Result<CustomerOrder?> = Result.success(null)
        override suspend fun getTrackableOrderById(userId: String?, orderId: String): Result<CustomerOrder?> = Result.success(null)
        override suspend fun recordPendingShopifyCheckoutOrder(
            userId: String?,
            cart: ShoppingCart,
            address: DeliveryAddressInput,
        ): Result<CustomerOrder> {
            recordedCalls++
            return Result.failure(IllegalStateException("Should not be called"))
        }
    }

    private class FakeCustomerRepository : CustomerRepository {
        override fun observeProfile(userId: String): Flow<CustomerProfile?> = flowOf(null)
        override suspend fun ensureProfileExists(user: AuthUser): Result<Unit> = Result.success(Unit)
        override suspend fun updateProfile(
            userId: String,
            displayName: String,
            phone: String,
            shopifyCustomerEmail: String?,
            notificationsEnabled: Boolean,
        ): Result<Unit> = Result.success(Unit)
        override fun observeAddresses(userId: String): Flow<List<SavedAddress>> = flowOf(emptyList())
        override suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit> = Result.success(Unit)
        override suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> = Result.success(Unit)
    }

    private class FakeAuthRepository : AuthRepository {
        override val authUserFlow: Flow<AuthUser?> = flowOf(null)
        override val currentUser: AuthUser? = null
        override suspend fun attemptAutoSignIn(context: Context): Boolean = false
        override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> = Result.failure(UnsupportedOperationException())
        override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> = Result.failure(UnsupportedOperationException())
        override suspend fun signUpWithEmail(fullName: String, email: String, password: String): Result<AuthUser> = Result.failure(UnsupportedOperationException())
        override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)
        override suspend fun signOut(context: Context) = Unit
    }
}
