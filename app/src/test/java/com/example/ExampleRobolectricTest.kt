package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app strings use Dawood Designers branding without Shopify and 5-tab labels`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Dawood Designers", appName)
    assertEquals("Bag", context.getString(R.string.nav_cart))
    assertEquals("Home", context.getString(R.string.nav_home))
    assertEquals("Brands", context.getString(R.string.nav_brands))
    assertEquals("Wishlist", context.getString(R.string.nav_wishlist))
    assertEquals("Account", context.getString(R.string.nav_account))

    val codButtonLabel = context.getString(R.string.action_place_order_cod)
    val missingTitle = context.getString(R.string.store_connection_missing_title)
    val missingBody = context.getString(R.string.store_connection_missing_body)

    assertFalse(codButtonLabel.contains("shopify", ignoreCase = true))
    assertFalse(missingTitle.contains("shopify", ignoreCase = true))
    assertFalse(missingBody.contains("shopify", ignoreCase = true))
  }
}
