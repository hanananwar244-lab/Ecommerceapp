package com.example.data.remote.shopify

object ShopifyGraphQLQueries {
    private const val PRODUCT_FRAGMENT = """
        fragment ProductFields on Product {
            id
            handle
            title
            description
            descriptionHtml
            vendor
            productType
            tags
            availableForSale
            priceRange {
                minVariantPrice { amount currencyCode }
            }
            compareAtPriceRange {
                minVariantPrice { amount currencyCode }
            }
            images(first: 10) {
                edges {
                    node { id url altText }
                }
            }
            options {
                id
                name
                values
            }
            variants(first: 50) {
                edges {
                    node {
                        id
                        title
                        sku
                        availableForSale
                        quantityAvailable
                        price { amount currencyCode }
                        compareAtPrice { amount currencyCode }
                        selectedOptions { name value }
                        image { id url altText }
                    }
                }
            }
            collections(first: 5) {
                edges {
                    node { handle }
                }
            }
        }
    """

    private const val CART_FRAGMENT = """
        fragment CartFields on Cart {
            id
            checkoutUrl
            totalQuantity
            discountCodes { code applicable }
            cost {
                subtotalAmount { amount currencyCode }
                totalAmount { amount currencyCode }
            }
            lines(first: 50) {
                edges {
                    node {
                        id
                        quantity
                        cost {
                            totalAmount { amount currencyCode }
                        }
                        merchandise {
                            ... on ProductVariant {
                                id
                                title
                                availableForSale
                                price { amount currencyCode }
                                selectedOptions { name value }
                                image { id url altText }
                                product {
                                    id
                                    handle
                                    title
                                }
                            }
                        }
                    }
                }
            }
        }
    """

    val SHOP_AND_BANNERS = """
        query ShopAndBanners {
            shop {
                name
                description
                brand {
                    coverImage {
                        image { id url altText }
                    }
                }
            }
            metaobjects(type: "hero_banner", first: 6) {
                edges {
                    node {
                        id
                        handle
                        fields {
                            key
                            value
                            reference {
                                ... on MediaImage {
                                    image { id url altText }
                                }
                            }
                        }
                    }
                }
            }
        }
    """.trimIndent()

    val COLLECTIONS_QUERY = """
        query GetCollections(${'$'}first: Int!) {
            collections(first: ${'$'}first) {
                edges {
                    node {
                        id
                        handle
                        title
                        description
                        image { id url altText }
                        products(first: 1, sortKey: BEST_SELLING) {
                            edges {
                                node {
                                    images(first: 1) {
                                        edges {
                                            node { id url altText }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    """.trimIndent()

    val MENU_QUERY = """
        query GetNavigationMenu(${'$'}handle: String!) {
            menu(handle: ${'$'}handle) {
                id
                handle
                title
                items {
                    id
                    title
                    url
                    type
                    resourceId
                    items {
                        id
                        title
                        url
                        type
                        resourceId
                        items {
                            id
                            title
                            url
                            type
                            resourceId
                        }
                    }
                }
            }
        }
    """.trimIndent()

    val PRODUCTS_QUERY = """
        $PRODUCT_FRAGMENT
        query GetProducts(${'$'}first: Int!, ${'$'}sortKey: ProductSortKeys, ${'$'}reverse: Boolean, ${'$'}query: String) {
            products(first: ${'$'}first, sortKey: ${'$'}sortKey, reverse: ${'$'}reverse, query: ${'$'}query) {
                edges {
                    node { ...ProductFields }
                }
            }
        }
    """.trimIndent()

    val COLLECTION_BY_HANDLE_QUERY = """
        $PRODUCT_FRAGMENT
        query GetCollectionByHandle(${'$'}handle: String!, ${'$'}first: Int!, ${'$'}sortKey: ProductCollectionSortKeys, ${'$'}reverse: Boolean) {
            collection(handle: ${'$'}handle) {
                id
                handle
                title
                description
                image { id url altText }
                products(first: ${'$'}first, sortKey: ${'$'}sortKey, reverse: ${'$'}reverse) {
                    edges {
                        node { ...ProductFields }
                    }
                }
            }
        }
    """.trimIndent()

    val PRODUCT_BY_HANDLE_QUERY = """
        $PRODUCT_FRAGMENT
        query GetProductByHandle(${'$'}handle: String!) {
            product(handle: ${'$'}handle) {
                ...ProductFields
            }
        }
    """.trimIndent()

    val CART_CREATE = """
        $CART_FRAGMENT
        mutation CartCreate(${'$'}input: CartInput!) {
            cartCreate(input: ${'$'}input) {
                cart { ...CartFields }
                userErrors { field message }
            }
        }
    """.trimIndent()

    val CART_QUERY = """
        $CART_FRAGMENT
        query GetCart(${'$'}id: ID!) {
            cart(id: ${'$'}id) {
                ...CartFields
            }
        }
    """.trimIndent()

    val CART_LINES_ADD = """
        $CART_FRAGMENT
        mutation CartLinesAdd(${'$'}cartId: ID!, ${'$'}lines: [CartLineInput!]!) {
            cartLinesAdd(cartId: ${'$'}cartId, lines: ${'$'}lines) {
                cart { ...CartFields }
                userErrors { field message }
            }
        }
    """.trimIndent()

    val CART_LINES_UPDATE = """
        $CART_FRAGMENT
        mutation CartLinesUpdate(${'$'}cartId: ID!, ${'$'}lines: [CartLineUpdateInput!]!) {
            cartLinesUpdate(cartId: ${'$'}cartId, lines: ${'$'}lines) {
                cart { ...CartFields }
                userErrors { field message }
            }
        }
    """.trimIndent()

    val CART_LINES_REMOVE = """
        $CART_FRAGMENT
        mutation CartLinesRemove(${'$'}cartId: ID!, ${'$'}lineIds: [ID!]!) {
            cartLinesRemove(cartId: ${'$'}cartId, lineIds: ${'$'}lineIds) {
                cart { ...CartFields }
                userErrors { field message }
            }
        }
    """.trimIndent()

    val CART_BUYER_IDENTITY_UPDATE = """
        $CART_FRAGMENT
        mutation CartBuyerIdentityUpdate(${'$'}cartId: ID!, ${'$'}buyerIdentity: CartBuyerIdentityInput!) {
            cartBuyerIdentityUpdate(cartId: ${'$'}cartId, buyerIdentity: ${'$'}buyerIdentity) {
                cart { ...CartFields }
                userErrors { field message }
            }
        }
    """.trimIndent()

    val CART_NOTE_UPDATE = """
        $CART_FRAGMENT
        mutation CartNoteUpdate(${'$'}cartId: ID!, ${'$'}note: String!) {
            cartNoteUpdate(cartId: ${'$'}cartId, note: ${'$'}note) {
                cart { ...CartFields }
                userErrors { field message }
            }
        }
    """.trimIndent()
}
