package com.example.utils

import androidx.annotation.DrawableRes
import com.example.R
import kotlin.math.abs

object CategoryIconResolver {

    private val fallbackPool = listOf(
        R.drawable.ic_cat_dress,
        R.drawable.ic_cat_kurti_set,
        R.drawable.ic_cat_unstitched,
        R.drawable.ic_cat_formal_bridal,
        R.drawable.ic_cat_winter_shawl,
        R.drawable.ic_cat_dupatta_scarf,
        R.drawable.ic_cat_bag_accessories,
        R.drawable.ic_cat_footwear,
        R.drawable.ic_cat_beauty,
        R.drawable.ic_cat_new_sale,
    )

    @DrawableRes
    fun resolveIconRes(handle: String, title: String): Int {
        val text = "$handle $title".lowercase()
        return when {
            containsAny(text, "beauty", "cosmetic", "lipstick", "makeup", "perfume", "fragrance", "skincare") ->
                R.drawable.ic_cat_beauty
            containsAny(text, "shoe", "heel", "footwear", "sandal", "khussa", "kolhapuri", "pump", "slipper") ->
                R.drawable.ic_cat_footwear
            containsAny(text, "bag", "clutch", "purse", "handbag", "tote", "jewel", "earring", "bangle", "accessor") ->
                R.drawable.ic_cat_bag_accessories
            containsAny(text, "dupatta", "shawl", "stole", "scarf", "chadar") ->
                R.drawable.ic_cat_dupatta_scarf
            containsAny(text, "bridal", "nikkah", "barat", "walima", "mehndi", "lehnga", "lehenga", "formal", "festive", "couture", "chiffon", "organza", "silk", "eid", "party", "luxury") ->
                R.drawable.ic_cat_formal_bridal
            containsAny(text, "velvet", "winter", "karandi", "khaddar", "marina", "linen", "pashmina", "wool", "coat", "jacket", "cape") ->
                R.drawable.ic_cat_winter_shawl
            containsAny(text, "unstitch", "lawn", "cambric", "cotton", "3pc", "3-pc", "3 piece", "3-piece", "fabric", "summer") ->
                R.drawable.ic_cat_unstitched
            containsAny(text, "kurti", "kurtis", "pret", "ready", "rtw", "stitched", "2pc", "2-pc", "2 piece", "2-piece", "top", "shirt", "co-ord", "coord", "tunic", "trouser") ->
                R.drawable.ic_cat_kurti_set
            containsAny(text, "dress", "frock", "maxi", "gown", "anarkali", "pishwas", "kaftan", "abaya") ->
                R.drawable.ic_cat_dress
            containsAny(text, "new", "arrival", "sale", "discount", "featured", "best", "trend", "deal", "hot", "special", "all") ->
                R.drawable.ic_cat_new_sale
            else -> {
                val key = handle.ifBlank { title }.lowercase()
                val idx = abs(key.hashCode()) % fallbackPool.size
                fallbackPool[idx]
            }
        }
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
