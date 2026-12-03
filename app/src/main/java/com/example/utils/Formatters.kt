package com.example.utils

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val pkrFormatter: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "PK")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun formatPkr(amount: Double): String {
        return "Rs. ${pkrFormatter.format(amount.toLong())}"
    }

    fun formatProductCount(count: Int?): String {
        return if (count != null && count > 0) "$count Pieces" else "Curated Collection"
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "Just now"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    /**
     * Converts Shopify GIDs or handles into Firestore-safe document IDs matching ^[a-zA-Z0-9_\-]+$.
     */
    fun sanitizeFirestoreId(raw: String, prefix: String = "id_"): String {
        val tail = raw.substringAfterLast('/')
        val cleaned = tail.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .take(110)
        return if (cleaned.isBlank()) "${prefix}${raw.hashCode().toUInt()}" else "$prefix$cleaned"
    }
}

object PakistanAddressCatalog {
    val provinces = listOf(
        "Punjab",
        "Sindh",
        "Khyber Pakhtunkhwa",
        "Islamabad Capital Territory",
        "Balochistan",
        "Gilgit-Baltistan",
        "Azad Jammu & Kashmir",
    )

    val popularCities = listOf(
        "Lahore",
        "Karachi",
        "Islamabad",
        "Rawalpindi",
        "Faisalabad",
        "Multan",
        "Peshawar",
        "Quetta",
        "Sialkot",
        "Gujranwala",
        "Hyderabad",
        "Bahawalpur",
    )
}
