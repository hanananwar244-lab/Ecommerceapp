package com.example.utils

import androidx.annotation.DrawableRes
import com.example.R
import com.example.domain.model.Product

data class DesignerBrand(
    val id: String,
    val name: String,
    val letter: Char,
    val monogram: String,
    val wordmarkTag: String,
    val bgColorHex: Long,
    val fgColorHex: Long,
    val accentColorHex: Long,
    val isSerif: Boolean = true,
    val isFlagship: Boolean = false,
    val verified: Boolean = true,
    val searchAliases: List<String> = emptyList(),
    val logoImageUrl: String? = null,
    val fallbackLogoUrl: String? = null,
    @DrawableRes val logoDrawableRes: Int? = null,
)

object BrandCatalog {

    private data class PalettePreset(
        val bgHex: Long,
        val fgHex: Long,
        val accentHex: Long,
        val isSerif: Boolean,
    )

    private val boutiquePalettes = listOf(
        PalettePreset(0xFF17171A, 0xFFFAF8F5, 0xFFD9B25F, true),   // Obsidian Noir + Gold
        PalettePreset(0xFF5E0B15, 0xFFFFF8F5, 0xFFE3BD6B, true),   // Royal Burgundy + Champagne
        PalettePreset(0xFFF6EFEA, 0xFF1A1818, 0xFFA10D19, true),   // Warm Silk Cream + Crimson
        PalettePreset(0xFF142923, 0xFFF7F4EC, 0xFFD8B86A, true),   // Deep Emerald + Zari Gold
        PalettePreset(0xFF192238, 0xFFF8F6F2, 0xFFE0B865, false),  // Midnight Sapphire + Gold
        PalettePreset(0xFF3A1D2B, 0xFFFFF7F8, 0xFFE8B4B8, true),   // Plum Velvet + Rose Gold
        PalettePreset(0xFF8B3222, 0xFFFFF6EE, 0xFFE6AD45, false),  // Handloom Terracotta + Ochre
        PalettePreset(0xFFF2ECE6, 0xFF231F20, 0xFF7D5A50, true),   // Taupe Atelier + Espresso
        PalettePreset(0xFF242428, 0xFFFFFFFF, 0xFFC59B47, false),  // Slate Charcoal + Brass
        PalettePreset(0xFF4A2511, 0xFFFFF8F0, 0xFFE2B45A, true),   // Heritage Bronze + Ivory
    )

    private val flagshipEntries = listOf(
        DesignerBrand(
            id = "khaadi",
            name = "Khaadi",
            letter = 'K',
            monogram = "K",
            wordmarkTag = "KHAADI",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = true,
            isFlagship = true,
            searchAliases = listOf("khaadi", "khaadi khas"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/commons/4/41/Khaadi_logo_%282022%29.png",
            fallbackLogoUrl = "https://images.seeklogo.com/logo-png/51/1/khaadi-logo-png_seeklogo-518601.png",
        ),
        DesignerBrand(
            id = "zellbury",
            name = "Zellbury",
            letter = 'Z',
            monogram = "Z",
            wordmarkTag = "ZELLBURY",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = false,
            isFlagship = true,
            searchAliases = listOf("zellbury"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/commons/b/b4/Zellbury_logo.png",
        ),
        DesignerBrand(
            id = "sapphire",
            name = "Sapphire",
            letter = 'S',
            monogram = "S",
            wordmarkTag = "SAPPHIRE",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = false,
            isFlagship = true,
            searchAliases = listOf("sapphire", "sapphire pakistan", "sapphire pk"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/commons/3/37/Sapphire_Logo_-_2023.png",
            fallbackLogoUrl = "https://images.seeklogo.com/logo-png/20/1/sapphire-logo-png_seeklogo-204092.png",
        ),
        DesignerBrand(
            id = "gul_ahmed",
            name = "Gul Ahmed",
            letter = 'G',
            monogram = "GA",
            wordmarkTag = "GUL AHMED",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = true,
            isFlagship = true,
            searchAliases = listOf("gul ahmed", "gul ahmad", "gulahmed"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/commons/e/ea/Gul_Ahmed_Textiles_logo_%282024%29.png",
            fallbackLogoUrl = "https://images.seeklogo.com/logo-png/22/1/gul-ahmed-logo-png_seeklogo-226323.png",
        ),
        DesignerBrand(
            id = "maria_b",
            name = "Maria B",
            letter = 'M',
            monogram = "MB",
            wordmarkTag = "MARIA.B",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = true,
            isFlagship = true,
            searchAliases = listOf("maria b", "maria.b", "mariab"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/26/Maria.B._logo.svg/640px-Maria.B._logo.svg.png",
            fallbackLogoUrl = "https://crystalpng.com/wp-content/uploads/2025/10/maria-b-logo.png",
        ),
        DesignerBrand(
            id = "nishat",
            name = "Nishat",
            letter = 'N',
            monogram = "N",
            wordmarkTag = "NISHAT",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = false,
            isFlagship = true,
            searchAliases = listOf("nishat", "nishat linen", "nishatlinen"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/ur/e/e5/Nishatlinen_logo.png",
            fallbackLogoUrl = "https://upload.wikimedia.org/wikipedia/commons/0/01/Nishat_Mills_Limited_logo.png",
        ),
        DesignerBrand(
            id = "alkaram",
            name = "Alkaram",
            letter = 'A',
            monogram = "AK",
            wordmarkTag = "ALKARAM",
            bgColorHex = 0xFFFFFFFF,
            fgColorHex = 0xFF171717,
            accentColorHex = 0xFFA10D19,
            isSerif = true,
            isFlagship = true,
            searchAliases = listOf("alkaram", "alkaram studio", "al karam"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/ur/0/08/Alkaram_Studio_logo.png",
            fallbackLogoUrl = "https://images.seeklogo.com/logo-png/53/1/alkaram-logo-png_seeklogo-534088.png",
        ),
    )

    private val flagshipByNormalizedName = flagshipEntries.associateBy { it.name.lowercase() }

    private data class RawBrandSpec(
        val letter: Char,
        val name: String,
        val aliases: List<String> = emptyList(),
        val logoImageUrl: String? = null,
        val fallbackLogoUrl: String? = null,
        @DrawableRes val logoDrawableRes: Int? = null,
    )

    private val directorySpecs: List<RawBrandSpec> = listOf(
        // A
        RawBrandSpec('A', "Addi Wears"),
        RawBrandSpec('A', "Afsanah"),
        RawBrandSpec('A', "Alkaram"),
        RawBrandSpec('A', "Anaya", aliases = listOf("anaya by kiran", "anaya by kiran chaudhry")),
        RawBrandSpec('A', "Anaya Noor"),
        RawBrandSpec('A', "Aneelas"),
        RawBrandSpec(
            letter = 'A',
            name = "Asim Jofa",
            logoImageUrl = "https://crystalpng.com/wp-content/uploads/2025/10/asim-jofa-logo.png",
        ),
        RawBrandSpec('A', "Ayleen"),
        // B
        RawBrandSpec('B', "Bana Dora"),
        RawBrandSpec(
            letter = 'B',
            name = "Bareeze",
            logoImageUrl = "https://images.seeklogo.com/logo-png/62/1/bareeze-logo-png_seeklogo-623990.png",
        ),
        RawBrandSpec('B', "Baroque"),
        RawBrandSpec('B', "Bin Ilyas"),
        RawBrandSpec('B', "Bin Saeed"),
        RawBrandSpec(
            letter = 'B',
            name = "Bonanza Satrangi",
            aliases = listOf("bonanza"),
            logoImageUrl = "https://images.seeklogo.com/logo-png/35/1/bonanza-logo-png_seeklogo-356693.png",
        ),
        // C
        RawBrandSpec(
            letter = 'C',
            name = "CHARIZMA",
            logoImageUrl = "https://houseofcharizma.com/cdn/shop/files/charizma-logo.webp",
        ),
        RawBrandSpec(
            letter = 'C',
            name = "Charizma",
            logoImageUrl = "https://houseofcharizma.com/cdn/shop/files/charizma-logo.webp",
        ),
        RawBrandSpec('C', "Crimson"),
        RawBrandSpec('C', "Cross Stitch"),
        // D
        RawBrandSpec(
            letter = 'D',
            name = "Dawood",
            aliases = listOf("dawood designers"),
            logoDrawableRes = R.drawable.dawood_official_logo,
        ),
        RawBrandSpec(
            letter = 'D',
            name = "DawoodDesigner",
            aliases = listOf("dawood designers", "dawood designer"),
            logoDrawableRes = R.drawable.dawood_official_logo,
        ),
        RawBrandSpec('D', "Dr.Haris", aliases = listOf("dr haris")),
        RawBrandSpec('D', "Dressline"),
        // E
        RawBrandSpec('E', "Elaf"),
        RawBrandSpec('E', "Ethnic*", aliases = listOf("ethnic")),
        // F
        RawBrandSpec('F', "Faiza Saqlain"),
        RawBrandSpec('F', "Feroza"),
        RawBrandSpec('F', "Firdous"),
        RawBrandSpec('F', "Fiza Noor"),
        RawBrandSpec('F', "Florent"),
        // G
        RawBrandSpec(
            letter = 'G',
            name = "Gul Ahmad",
            aliases = listOf("gul ahmed"),
            logoImageUrl = "https://upload.wikimedia.org/wikipedia/commons/e/ea/Gul_Ahmed_Textiles_logo_%282024%29.png",
            fallbackLogoUrl = "https://images.seeklogo.com/logo-png/22/1/gul-ahmed-logo-png_seeklogo-226323.png",
        ),
        RawBrandSpec('G', "Gul Ahmed", aliases = listOf("gul ahmad")),
        // H
        RawBrandSpec('H', "Haya"),
        RawBrandSpec('H', "Hijab Omer"),
        // I
        RawBrandSpec('I', "Imported*", aliases = listOf("imported", "lmported")),
        RawBrandSpec('I', "lmported*", aliases = listOf("lmported", "imported")),
        RawBrandSpec('I', "Imrozia"),
        RawBrandSpec('I', "Iznik"),
        // J
        RawBrandSpec('J', "Jacquard*", aliases = listOf("jacquard")),
        // K
        RawBrandSpec('K', "Kayseria"),
        RawBrandSpec('K', "Khaadi"),
        // L
        RawBrandSpec('L', "Lala"),
        RawBrandSpec('L', "Lulusar"),
        // M
        RawBrandSpec('M', "Mahnur"),
        RawBrandSpec('M', "Maria B"),
        RawBrandSpec('M', "Mashaim"),
        RawBrandSpec('M', "Mausummery"),
        RawBrandSpec('M', "Mens-Wear*", aliases = listOf("mens-wear", "mens wear", "menswear")),
        RawBrandSpec('M', "Mix Brand*", aliases = listOf("mix brand", "mix brands")),
        RawBrandSpec('M', "Mix Brands*", aliases = listOf("mix brands", "mix brand")),
        RawBrandSpec('M', "Monal"),
        RawBrandSpec('M', "Motifz"),
        RawBrandSpec('M', "Murashe"),
        // N
        RawBrandSpec('N', "Nishat", aliases = listOf("nishat linen")),
        RawBrandSpec('N', "Nureh"),
        // P
        RawBrandSpec('P', "Pak Fabrics"),
        RawBrandSpec('P', "Paltar"),
        RawBrandSpec('P', "Parishay"),
        RawBrandSpec('P', "Popular*", aliases = listOf("popular")),
        // Q
        RawBrandSpec('Q', "Qalamkar"),
        // R
        RawBrandSpec('R', "Raiha"),
        RawBrandSpec('R', "Rajbari"),
        RawBrandSpec('R', "Rang Preet"),
        RawBrandSpec('R', "Rang Rasiya"),
        RawBrandSpec('R', "Reemse"),
        RawBrandSpec('R', "Ronaq"),
        // S
        RawBrandSpec('S', "Sabyasachi"),
        RawBrandSpec('S', "Safa Noor"),
        RawBrandSpec('S', "Safina"),
        RawBrandSpec('S', "Sapphire"),
        RawBrandSpec('S', "Saya"),
        RawBrandSpec('S', "Shanaya"),
        RawBrandSpec('S', "Sheenora"),
        RawBrandSpec('S', "silknstories", aliases = listOf("silk n stories", "silk stories")),
        RawBrandSpec('S', "Sohaye"),
        // T
        RawBrandSpec('T', "Tawakkal"),
        // U
        RawBrandSpec('U', "Uneq"),
        RawBrandSpec('U', "Urge"),
        // V
        RawBrandSpec('V', "Vanya"),
        // Z
        RawBrandSpec('Z', "Zaira"),
        RawBrandSpec('Z', "Zainab Chottani"),
        RawBrandSpec('Z', "Zara Shahjahan"),
        RawBrandSpec('Z', "Zarmeen & Emaan", aliases = listOf("zarmeen", "zarmeen emaan")),
        RawBrandSpec('Z', "Zellbury"),
        RawBrandSpec('Z', "Zesh"),
    )

    val featuredFlagshipBrands: List<DesignerBrand> = flagshipEntries

    val allBrands: List<DesignerBrand> = directorySpecs.mapIndexed { idx, spec ->
        flagshipByNormalizedName[spec.name.lowercase()] ?: buildBrandEntry(idx, spec)
    }

    val brandsGroupedByLetter: Map<Char, List<DesignerBrand>> =
        allBrands.groupBy { it.letter }.toSortedMap()

    val alphabetLetters: List<Char> = brandsGroupedByLetter.keys.toList()

    private val normalizedBrandKeys: Set<String> = allBrands
        .flatMap { brand ->
            listOf(
                brand.name.trim().lowercase(),
                cleanToken(brand.name),
            ) + brand.searchAliases.map { it.lowercase() }
        }
        .filter { it.isNotBlank() }
        .toSet()

    private fun buildBrandEntry(index: Int, spec: RawBrandSpec): DesignerBrand {
        val clean = spec.name.removeSuffix("*").trim()
        val palette = boutiquePalettes[(index + spec.letter.code) % boutiquePalettes.size]
        val words = clean.split(Regex("[\\s.&-]+")).filter { it.isNotBlank() }
        val monogram = when {
            words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
            clean.length >= 2 -> clean.take(2).uppercase()
            else -> clean.uppercase().ifBlank { "DD" }
        }
        val tag = clean.uppercase().take(12)
        val slug = clean.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "brand_$index" }
        val aliases = (listOf(spec.name.lowercase(), clean.lowercase()) + spec.aliases).distinct()

        return DesignerBrand(
            id = "${slug}_$index",
            name = spec.name,
            letter = spec.letter,
            monogram = monogram,
            wordmarkTag = tag,
            bgColorHex = palette.bgHex,
            fgColorHex = palette.fgHex,
            accentColorHex = palette.accentHex,
            isSerif = palette.isSerif,
            isFlagship = false,
            verified = true,
            searchAliases = aliases,
            logoImageUrl = spec.logoImageUrl,
            fallbackLogoUrl = spec.fallbackLogoUrl,
            logoDrawableRes = spec.logoDrawableRes,
        )
    }

    fun findBrandByName(name: String): DesignerBrand {
        val target = name.trim()
        allBrands.firstOrNull { it.name.equals(target, ignoreCase = true) }?.let { return it }
        val cleaned = cleanToken(target)
        allBrands.firstOrNull { cleanToken(it.name) == cleaned }?.let { return it }
        return buildBrandEntry(
            index = kotlin.math.abs(target.hashCode()),
            spec = RawBrandSpec(
                letter = target.firstOrNull()?.uppercaseChar() ?: 'D',
                name = target.ifBlank { "Dawood Designers" },
            ),
        )
    }

    fun isCatalogBrand(vendor: String): Boolean {
        val norm = vendor.trim().lowercase()
        if (norm.isBlank()) return false
        val cleaned = cleanToken(norm)
        if (norm in normalizedBrandKeys || cleaned in normalizedBrandKeys) return true
        return normalizedBrandKeys.any { key ->
            key.length >= 3 && matchesWholeOrBoundary(cleaned, key)
        }
    }

    fun brandTokens(brandName: String): List<String> {
        val entry = allBrands.firstOrNull { it.name.equals(brandName.trim(), ignoreCase = true) }
        val baseClean = cleanToken(brandName)
        val rawLower = brandName.trim().lowercase()
        val extraAliases = entry?.searchAliases.orEmpty()
        return (listOf(rawLower, baseClean) + extraAliases)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    fun brandSlugCandidates(brandName: String): List<String> {
        val tokens = brandTokens(brandName)
        return tokens.map { token ->
            cleanToken(token)
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
        }.filter { it.isNotBlank() }.distinct()
    }

    fun matchesProduct(product: Product, brandName: String): Boolean {
        val targetClean = cleanToken(brandName)
        if (targetClean.isBlank()) return true

        val vendorRaw = product.vendor.trim().lowercase()
        val vendorClean = cleanToken(vendorRaw)

        // Prevent sub-brands like "Anaya Noor" or "Safa Noor" from falsely matching "Anaya"
        if (targetClean == "anaya" && vendorClean == "anaya noor") return false

        val tokens = brandTokens(brandName)
        val slugs = brandSlugCandidates(brandName).toSet()

        if (tokens.any { token ->
                vendorRaw == token ||
                    vendorClean == cleanToken(token) ||
                    matchesWholeOrBoundary(vendorRaw, token)
            }
        ) {
            return true
        }

        if (product.tags.any { tag -> tokens.any { token -> matchesWholeOrBoundary(tag, token) } }) {
            return true
        }

        if (product.collections.any { colHandle ->
                colHandle.trim().lowercase() in slugs ||
                    tokens.any { token -> matchesWholeOrBoundary(colHandle.replace('-', ' '), token) }
            }
        ) {
            return true
        }

        return tokens.any { token ->
            cleanToken(token).length >= 3 && matchesWholeOrBoundary(product.title, token)
        }
    }

    private fun cleanToken(value: String): String =
        value.trim().lowercase().removeSuffix("*").trim()

    private fun matchesWholeOrBoundary(haystack: String, needle: String): Boolean {
        val h = cleanToken(haystack)
        val n = cleanToken(needle)
        if (h.isBlank() || n.isBlank()) return false
        if (h == n) return true
        val escaped = Regex.escape(n)
        return Regex("""(^|[\s\-_/.,&*])$escaped($|[\s\-_/.,&*])""").containsMatchIn(h)
    }
}
