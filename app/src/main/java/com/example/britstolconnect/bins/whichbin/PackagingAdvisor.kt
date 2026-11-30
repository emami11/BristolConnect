package com.example.britstolconnect.bins.whichbin

import com.example.britstolconnect.bins.data.remote.OffPackaging

/** Advice for one part of a product's packaging, e.g. "Bottle (plastic)" -> red bag. */
data class PackagingAdvice(
    val part: String,
    val disposal: Disposal
)

/** Barcodes are 8, 12, 13 or 14 digits (EAN-8, UPC-A, EAN-13, GTIN-14). Returns digits only, or null. */
fun normaliseBarcode(input: String): String? {
    val digits = input.filterNot { it.isWhitespace() }
    return digits.takeIf { it.length in setOf(8, 12, 13, 14) && it.all(Char::isDigit) }
}

/** "en:pet-1-polyethylene-terephthalate" -> "pet 1 polyethylene terephthalate" */
private fun clean(tag: String?): String? =
    tag?.substringAfter(':')?.replace('-', ' ')?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

private val softPlasticShapes = listOf("film", "bag", "wrapper", "sachet", "pouch", "wrap", "packet")

/**
 * Bristol's rules applied to Open Food Facts packaging data:
 * glass -> black box; metal and rigid plastic -> red bag; card, paper and cartons -> blue bag;
 * soft plastic, film and polystyrene -> black bin. Returns null if we can't tell.
 */
fun disposalFor(materialTag: String?, shapeTag: String?): Disposal? {
    val material = clean(materialTag).orEmpty()
    val shape = clean(shapeTag).orEmpty()

    return when {
        "glass" in material -> Disposal.BLACK_BOX
        listOf("alumin", "steel", "metal", "tinplate").any { it in material } -> Disposal.RED_BAG
        shape == "brick" || "carton" in material || "tetra" in material -> Disposal.BLUE_BAG
        listOf("cardboard", "paper", "card").any { it in material } -> Disposal.BLUE_BAG
        "polystyrene" in material || material.startsWith("ps 6") -> Disposal.BLACK_BIN
        "ldpe" in material || "film" in material -> Disposal.BLACK_BIN
        isPlastic(material) && softPlasticShapes.any { it in shape } -> Disposal.BLACK_BIN
        isPlastic(material) -> Disposal.RED_BAG
        material.isEmpty() && shape == "can" -> Disposal.RED_BAG
        else -> null
    }
}

private fun isPlastic(material: String): Boolean =
    listOf("plastic", "pet", "hdpe", "polypropylene", "polyethylene", "pp 5", "pvc").any { it in material }

/** A readable name for a packaging part, e.g. "Bottle (plastic)". */
fun describePart(materialTag: String?, shapeTag: String?): String {
    val shape = clean(shapeTag)?.replaceFirstChar { it.uppercase() } ?: "Packaging"
    val material = clean(materialTag)?.let { simplifyMaterial(it) }
    return if (material != null) "$shape ($material)" else shape
}

private fun simplifyMaterial(material: String): String = when {
    "glass" in material -> "glass"
    listOf("alumin", "steel", "metal", "tinplate").any { it in material } -> "metal"
    "carton" in material || "tetra" in material -> "carton"
    listOf("cardboard", "paper", "card").any { it in material } -> "card/paper"
    "polystyrene" in material -> "polystyrene"
    isPlastic(material) || "ldpe" in material -> "plastic"
    else -> material
}

/**
 * Advice for every packaging part we recognise. Uses the detailed "packagings" list if present,
 * otherwise falls back to the product's material tags. Duplicates are removed.
 */
fun adviseFor(packagings: List<OffPackaging>, materialTags: List<String>): List<PackagingAdvice> {
    val parts = packagings.ifEmpty { materialTags.map { OffPackaging(material = it) } }
    return parts
        .mapNotNull { part ->
            disposalFor(part.material, part.shape)?.let { PackagingAdvice(describePart(part.material, part.shape), it) }
        }
        .distinct()
}
