package com.example.data.remote.shopify

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class GraphQLResponse<T>(
    val data: T? = null,
    val errors: List<GraphQLError>? = null,
)

@Serializable
data class GraphQLError(
    val message: String = "",
)

@Serializable
data class ShopifyUserError(
    val field: List<String>? = null,
    val message: String = "",
)

@Serializable
data class MoneyDto(
    val amount: String = "0.0",
    val currencyCode: String = "PKR",
)

@Serializable
data class ImageDto(
    val id: String? = null,
    val url: String = "",
    val altText: String? = null,
)

@Serializable
data class ImageEdgeDto(
    val node: ImageDto,
)

@Serializable
data class ImageConnectionDto(
    val edges: List<ImageEdgeDto> = emptyList(),
)

@Serializable
data class SelectedOptionDto(
    val name: String = "",
    val value: String = "",
)

@Serializable
data class ProductOptionDto(
    val id: String = "",
    val name: String = "",
    val values: List<String> = emptyList(),
)

@Serializable
data class ProductVariantDto(
    val id: String = "",
    val title: String = "",
    val sku: String? = null,
    val availableForSale: Boolean = false,
    val quantityAvailable: Int? = null,
    val price: MoneyDto = MoneyDto(),
    val compareAtPrice: MoneyDto? = null,
    val selectedOptions: List<SelectedOptionDto> = emptyList(),
    val image: ImageDto? = null,
)

@Serializable
data class VariantEdgeDto(
    val node: ProductVariantDto,
)

@Serializable
data class VariantConnectionDto(
    val edges: List<VariantEdgeDto> = emptyList(),
)

@Serializable
data class PriceRangeDto(
    val minVariantPrice: MoneyDto = MoneyDto(),
)

@Serializable
data class CollectionRefDto(
    val handle: String = "",
)

@Serializable
data class CollectionRefEdgeDto(
    val node: CollectionRefDto,
)

@Serializable
data class CollectionRefConnectionDto(
    val edges: List<CollectionRefEdgeDto> = emptyList(),
)

@Serializable
data class ProductDto(
    val id: String = "",
    val handle: String = "",
    val title: String = "",
    val description: String = "",
    val descriptionHtml: String = "",
    val vendor: String = "Dawood Designers",
    val productType: String = "",
    val tags: List<String> = emptyList(),
    val availableForSale: Boolean = false,
    val priceRange: PriceRangeDto = PriceRangeDto(),
    val compareAtPriceRange: PriceRangeDto? = null,
    val images: ImageConnectionDto = ImageConnectionDto(),
    val options: List<ProductOptionDto> = emptyList(),
    val variants: VariantConnectionDto = VariantConnectionDto(),
    val collections: CollectionRefConnectionDto? = null,
)

@Serializable
data class ProductEdgeDto(
    val node: ProductDto,
)

@Serializable
data class ProductConnectionDto(
    val edges: List<ProductEdgeDto> = emptyList(),
)

@Serializable
data class CollectionDto(
    val id: String = "",
    val handle: String = "",
    val title: String = "",
    val description: String = "",
    val image: ImageDto? = null,
    val products: ProductConnectionDto? = null,
)

@Serializable
data class CollectionEdgeDto(
    val node: CollectionDto,
)

@Serializable
data class CollectionConnectionDto(
    val edges: List<CollectionEdgeDto> = emptyList(),
)

@Serializable
data class ProductsDataDto(
    val products: ProductConnectionDto? = null,
)

@Serializable
data class CollectionsDataDto(
    val collections: CollectionConnectionDto? = null,
)

@Serializable
data class CollectionByHandleDataDto(
    val collection: CollectionDto? = null,
)

@Serializable
data class ProductByHandleDataDto(
    val product: ProductDto? = null,
)

@Serializable
data class MenuItemDto(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val type: String = "",
    val resourceId: String? = null,
    val items: List<MenuItemDto> = emptyList(),
)

@Serializable
data class MenuDto(
    val id: String = "",
    val handle: String = "",
    val title: String = "",
    val items: List<MenuItemDto> = emptyList(),
)

@Serializable
data class MenuDataDto(
    val menu: MenuDto? = null,
)

@Serializable
data class CartMerchandiseProductDto(
    val id: String = "",
    val handle: String = "",
    val title: String = "",
)

@Serializable
data class CartMerchandiseDto(
    val id: String = "",
    val title: String = "",
    val availableForSale: Boolean = true,
    val price: MoneyDto = MoneyDto(),
    val selectedOptions: List<SelectedOptionDto> = emptyList(),
    val image: ImageDto? = null,
    val product: CartMerchandiseProductDto = CartMerchandiseProductDto(),
)

@Serializable
data class CartLineCostDto(
    val totalAmount: MoneyDto = MoneyDto(),
)

@Serializable
data class CartLineDto(
    val id: String = "",
    val quantity: Int = 1,
    val merchandise: CartMerchandiseDto = CartMerchandiseDto(),
    val cost: CartLineCostDto = CartLineCostDto(),
)

@Serializable
data class CartLineEdgeDto(
    val node: CartLineDto,
)

@Serializable
data class CartLineConnectionDto(
    val edges: List<CartLineEdgeDto> = emptyList(),
)

@Serializable
data class CartCostDto(
    val subtotalAmount: MoneyDto = MoneyDto(),
    val totalAmount: MoneyDto = MoneyDto(),
)

@Serializable
data class CartDiscountCodeDto(
    val code: String = "",
    val applicable: Boolean = false,
)

@Serializable
data class CartDto(
    val id: String = "",
    val checkoutUrl: String = "",
    val totalQuantity: Int = 0,
    val lines: CartLineConnectionDto = CartLineConnectionDto(),
    val cost: CartCostDto = CartCostDto(),
    val discountCodes: List<CartDiscountCodeDto> = emptyList(),
)

@Serializable
data class CartPayloadDto(
    val cart: CartDto? = null,
    val userErrors: List<ShopifyUserError> = emptyList(),
)

@Serializable
data class CartCreateDataDto(
    val cartCreate: CartPayloadDto? = null,
)

@Serializable
data class CartQueryDataDto(
    val cart: CartDto? = null,
)

@Serializable
data class CartLinesAddDataDto(
    val cartLinesAdd: CartPayloadDto? = null,
)

@Serializable
data class CartLinesUpdateDataDto(
    val cartLinesUpdate: CartPayloadDto? = null,
)

@Serializable
data class CartLinesRemoveDataDto(
    val cartLinesRemove: CartPayloadDto? = null,
)

@Serializable
data class CartBuyerIdentityUpdateDataDto(
    val cartBuyerIdentityUpdate: CartPayloadDto? = null,
)

@Serializable
data class CartNoteUpdateDataDto(
    val cartNoteUpdate: CartPayloadDto? = null,
)

@Serializable
data class MetaobjectFieldDto(
    val key: String = "",
    val value: String? = null,
    val reference: MetaobjectReferenceDto? = null,
)

@Serializable
data class MetaobjectReferenceDto(
    val image: ImageDto? = null,
)

@Serializable
data class MetaobjectDto(
    val id: String = "",
    val handle: String = "",
    val fields: List<MetaobjectFieldDto> = emptyList(),
)

@Serializable
data class MetaobjectEdgeDto(
    val node: MetaobjectDto,
)

@Serializable
data class MetaobjectConnectionDto(
    val edges: List<MetaobjectEdgeDto> = emptyList(),
)

@Serializable
data class BrandImageContainerDto(
    val image: ImageDto? = null,
)

@Serializable
data class BrandDto(
    val coverImage: BrandImageContainerDto? = null,
)

@Serializable
data class ShopDto(
    val name: String = "Dawood Designers",
    val description: String? = null,
    val brand: BrandDto? = null,
)

@Serializable
data class ShopAndBannersDataDto(
    val shop: ShopDto? = null,
    val metaobjects: MetaobjectConnectionDto? = null,
)

@Serializable
data class GraphQLRequestPayload(
    val query: String,
    val variables: Map<String, JsonElement> = emptyMap(),
)
