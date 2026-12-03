package com.example.presentation.info

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.presentation.components.DawoodBrandWordmark
import com.example.presentation.components.GlassCard
import com.example.utils.CustomTabsLauncher
import com.example.utils.ShopifyConfig

@Composable
fun AboutDawoodScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    InfoScaffold(title = "About Dawood Designers", onBack = onBack) {
        DawoodBrandWordmark()
        Image(
            painter = painterResource(id = R.drawable.img_atelier_craft),
            contentDescription = "Dawood Designers Atelier",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(MaterialTheme.shapes.large),
        )
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("Our Heritage & Craft", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Dawood Designers brings contemporary Pakistani luxury fashion—spanning Unstitched 3PC, Unstitched 2PC, Embroidered Pret, Velvet Shawls, and Men's Wear—directly from our official storefront to your wardrobe across Pakistan.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { CustomTabsLauncher.openCheckoutUrl(context, ShopifyConfig.STORE_URL) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Visit dawooddesigners.com")
            }
        }
    }
}

@Composable
fun CustomerSupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    InfoScaffold(title = "Contact & Customer Support", onBack = onBack) {
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("We're Here to Assist You", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "For sizing guidance, fabric inquiries, Cash on Delivery (COD) confirmation, or exchange requests across Pakistan, reach our client concierge through our official storefront.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Official Website: https://dawooddesigners.com", style = MaterialTheme.typography.titleSmall)
            Text("Currency: Pakistani Rupee (PKR)", style = MaterialTheme.typography.bodyMedium)
            Text("Primary Payment: Cash on Delivery (COD)", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = { CustomTabsLauncher.openCheckoutUrl(context, "${ShopifyConfig.STORE_URL}/pages/contact") },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Open Official Support Page")
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    InfoScaffold(title = "Privacy Policy", onBack = onBack) {
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("Customer Data & Security", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "1. Guest browsing, search, and Cash on Delivery checkout operate without mandatory registration.\n\n" +
                    "2. When you sign in with Google, your profile, saved Pakistan delivery addresses, wishlist, and order summaries are protected by Firebase Authentication and per-user Firestore security rules.\n\n" +
                    "3. Official checkout and payment processing are handled securely via Dawood Designers over HTTPS.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TermsConditionsScreen(onBack: () -> Unit) {
    InfoScaffold(title = "Terms & Conditions", onBack = onBack) {
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("Orders, Pricing & Exchanges", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "1. All product pricing, availability, and promotional markdowns are retrieved live from Dawood Designers in PKR.\n\n" +
                    "2. Cash on Delivery (COD) orders are confirmed through Dawood Designers' official checkout flow.\n\n" +
                    "3. Exchanges apply to unworn, unwashed items with intact tags within 7 days of delivery in accordance with official store policy.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            content()
        }
    }
}
