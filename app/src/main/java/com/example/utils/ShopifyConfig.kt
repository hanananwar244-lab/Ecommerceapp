package com.example.utils

import com.example.BuildConfig

object ShopifyConfig {
    const val STORE_DOMAIN: String = BuildConfig.SHOPIFY_STORE_DOMAIN
    const val API_VERSION: String = BuildConfig.SHOPIFY_API_VERSION
    const val STORE_URL: String = "https://$STORE_DOMAIN"
    const val GRAPHQL_ENDPOINT: String = "https://$STORE_DOMAIN/api/$API_VERSION/graphql.json"
    const val STANDARD_DELIVERY_FEE_PKR: Double = 200.0

    val storefrontToken: String
        get() = BuildConfig.SHOPIFY_STOREFRONT_TOKEN.trim()

    val isConfigured: Boolean
        get() = storefrontToken.isNotBlank() &&
            storefrontToken != "YOUR_SHOPIFY_STOREFRONT_ACCESS_TOKEN"
}
