package com.example.ai

import com.example.model.*
import kotlin.math.roundToInt

object WardrobeIntelligenceEngine {

    // Compatible Category Pairs
    fun areCategoriesPairable(itemA: ClothingItem, itemB: ClothingItem): Boolean {
        if (itemA.id == itemB.id) return false
        val catA = itemA.category
        val catB = itemB.category

        if (catA == catB && catA in listOf("Tops", "Bottoms", "Shoes")) return false

        // Top + Bottom
        if ((catA in listOf("Tops", "Formalwear", "Sportswear") && catB == "Bottoms") ||
            (catB in listOf("Tops", "Formalwear", "Sportswear") && catA == "Bottoms")) return true

        // Top/Bottom + Shoes
        if ((catA in listOf("Tops", "Bottoms", "Formalwear") && catB == "Shoes") ||
            (catB in listOf("Tops", "Bottoms", "Formalwear") && catA == "Shoes")) return true

        // Top/Bottom + Outerwear
        if ((catA in listOf("Tops", "Bottoms", "Shoes") && catB == "Outerwear") ||
            (catB in listOf("Tops", "Bottoms", "Shoes") && catA == "Outerwear")) return true

        // Accessories pair with anything
        if (catA == "Accessories" || catB == "Accessories") return true

        return true
    }

    // Color Harmony Evaluation
    fun evaluateColorHarmony(colorA: String, colorB: String): Boolean {
        val neutrals = setOf("black", "white", "navy", "grey", "charcoal", "beige", "cream", "khaki", "brown", "tan", "silver")
        val a = colorA.lowercase()
        val b = colorB.lowercase()

        // Neutrals always harmonize with everything
        if (neutrals.contains(a) || neutrals.contains(b)) return true

        // Classic harmonious pairs
        val harmonious = setOf(
            setOf("blue", "brown"),
            setOf("olive", "beige"),
            setOf("green", "brown"),
            setOf("burgundy", "navy"),
            setOf("blue", "tan")
        )
        return harmonious.contains(setOf(a, b))
    }

    // Compute compatibility between two items
    fun areItemsCompatible(itemA: ClothingItem, itemB: ClothingItem): Boolean {
        if (!areCategoriesPairable(itemA, itemB)) return false

        // Check color harmony across all color combinations
        val colorsA = if (itemA.colors.isEmpty()) listOf("Neutral") else itemA.colors
        val colorsB = if (itemB.colors.isEmpty()) listOf("Neutral") else itemB.colors
        val hasHarmoniousColor = colorsA.any { ca -> colorsB.any { cb -> evaluateColorHarmony(ca, cb) } }

        if (!hasHarmoniousColor) return false

        // Check style clash (e.g. Sportswear with strictly Formal items)
        if ((itemA.style == "Sporty" && itemB.style == "Formal") ||
            (itemB.style == "Sporty" && itemA.style == "Formal")) return false

        return true
    }

    // Find all compatible items for a target item
    fun findCompatibleItems(target: ClothingItem, wardrobe: List<ClothingItem>): List<ClothingItem> {
        return wardrobe.filter { other ->
            other.id != target.id && areItemsCompatible(target, other)
        }
    }

    // Calculate how many meaningful complete outfits an item can produce
    fun countOutfitsForItem(target: ClothingItem, wardrobe: List<ClothingItem>): Int {
        val available = wardrobe.filter { it.laundryStatus == "Available" }
        val compatible = findCompatibleItems(target, available)

        val tops = if (target.category in listOf("Tops", "Formalwear", "Sportswear")) listOf(target)
                   else compatible.filter { it.category in listOf("Tops", "Formalwear", "Sportswear") }
        val bottoms = if (target.category == "Bottoms") listOf(target)
                      else compatible.filter { it.category == "Bottoms" }
        val shoes = if (target.category == "Shoes") listOf(target)
                    else compatible.filter { it.category == "Shoes" }

        if (tops.isEmpty() || bottoms.isEmpty() || shoes.isEmpty()) {
            return compatible.size.coerceAtLeast(1)
        }

        var validCombinations = 0
        for (top in tops.take(5)) {
            for (bottom in bottoms.take(5)) {
                if (areItemsCompatible(top, bottom)) {
                    for (shoe in shoes.take(4)) {
                        if (areItemsCompatible(bottom, shoe)) {
                            validCombinations++
                        }
                    }
                }
            }
        }
        return validCombinations.coerceAtLeast(1)
    }

    // Generate style variations for "Style This Item" (Look 1: Casual, Look 2: Smart Casual, etc.)
    fun generateLooksForItem(target: ClothingItem, wardrobe: List<ClothingItem>): List<Outfit> {
        val stylesToMake = listOf("Smart Casual", "Casual", "Minimal", "Formal")
        val looks = mutableListOf<Outfit>()
        val compatible = findCompatibleItems(target, wardrobe)

        for (st in stylesToMake) {
            val matchedItems = mutableListOf<ClothingItem>()
            matchedItems.add(target)

            val neededCategories = mutableListOf<String>()
            if (target.category !in listOf("Tops", "Formalwear", "Sportswear")) neededCategories.add("Tops")
            if (target.category != "Bottoms") neededCategories.add("Bottoms")
            if (target.category != "Shoes") neededCategories.add("Shoes")

            for (cat in neededCategories) {
                val candidate = compatible.firstOrNull { it.category == cat && (it.style == st || it.style == "Smart Casual") }
                    ?: compatible.firstOrNull { it.category == cat }
                if (candidate != null) matchedItems.add(candidate)
            }

            if (matchedItems.size >= 2) {
                looks.add(
                    Outfit(
                        id = "look_${target.id}_$st",
                        name = "$st Look",
                        itemIds = matchedItems.map { it.id },
                        style = st,
                        occasion = if (st == "Formal") "Office / Event" else "University / Casual",
                        weather = "All Weather",
                        explanation = "A cohesive $st aesthetic centered around ${target.name}.",
                        confidence = 92
                    )
                )
            }
        }
        return looks
    }

    // Wardrobe Gap Analysis: Detect missing wardrobe pieces that would unlock maximum outfits
    fun analyzeWardrobeGaps(wardrobe: List<ClothingItem>): List<WardrobeGap> {
        val gaps = mutableListOf<WardrobeGap>()
        val tops = wardrobe.filter { it.category in listOf("Tops", "Formalwear") }
        val bottoms = wardrobe.filter { it.category == "Bottoms" }
        val shoes = wardrobe.filter { it.category == "Shoes" }
        val outerwear = wardrobe.filter { it.category == "Outerwear" }

        val hasFormalShoes = shoes.any { it.style == "Formal" }
        val hasSmartChinos = bottoms.any { it.name.contains("Chino", ignoreCase = true) || it.colors.contains("Beige") }
        val hasOuterwear = outerwear.isNotEmpty()

        if (!hasFormalShoes) {
            gaps.add(
                WardrobeGap(
                    title = "Formal Footwear Gap",
                    description = "You have ${tops.size} tops and ${bottoms.size} bottoms, but lack formal leather shoes or loafers. Adding versatile dress shoes will unlock sharp formal and business combinations.",
                    potentialOutfitsUnlocked = 14,
                    recommendedItemName = "Black Leather Loafers / Derby Shoes"
                )
            )
        }

        if (!hasSmartChinos) {
            gaps.add(
                WardrobeGap(
                    title = "Versatile Chinos Gap",
                    description = "Adding neutral beige or olive chinos connects seamlessly with your ${tops.size} shirts, significantly improving daily color rotation.",
                    potentialOutfitsUnlocked = 11,
                    recommendedItemName = "Beige Slim Chinos"
                )
            )
        }

        if (!hasOuterwear) {
            gaps.add(
                WardrobeGap(
                    title = "Layering Outerwear Gap",
                    description = "A classic overshirt or casual bomber jacket will allow easy temperature adaptation for chilly evenings and indoor air-conditioning.",
                    potentialOutfitsUnlocked = 8,
                    recommendedItemName = "Navy Overshirt / Bomber"
                )
            )
        }

        return gaps
    }

    // Wardrobe Health & Analytics Calculation
    fun calculateAnalytics(wardrobe: List<ClothingItem>): WardrobeAnalytics {
        val total = wardrobe.size
        val totalWorn = wardrobe.sumOf { it.wearCount }
        val usedItems = wardrobe.count { it.wearCount > 0 }
        val utilization = if (total > 0) ((usedItems.toDouble() / total) * 100).roundToInt() else 0

        val mostWorn = wardrobe.maxByOrNull { it.wearCount }
        val neglected = wardrobe.filter { it.wearCount <= 1 }

        val styleDist = wardrobe.groupingBy { it.style }.eachCount()
        val colorDist = wardrobe.flatMap { it.colors }.groupingBy { it }.eachCount()

        val totalOutfits = wardrobe.sumOf { countOutfitsForItem(it, wardrobe) } / 3

        return WardrobeAnalytics(
            totalItems = total,
            totalWornTimes = totalWorn,
            utilizationPercentage = utilization,
            mostWornItem = mostWorn,
            neglectedItems = neglected,
            styleDistribution = styleDist,
            colorDistribution = colorDist,
            totalPossibleOutfits = totalOutfits.coerceAtLeast(1)
        )
    }

    // Capsule Wardrobe: Pick 10 most versatile items for maximum outfit combinations
    fun generateCapsuleWardrobe(wardrobe: List<ClothingItem>, limit: Int = 10): List<ClothingItem> {
        return wardrobe.sortedByDescending { item ->
            countOutfitsForItem(item, wardrobe) + (if (item.favorite) 10 else 0)
        }.take(limit)
    }

    // Travel Packing Optimizer
    fun generatePackingPlan(
        destination: String,
        daysCount: Int,
        activities: List<String>,
        wardrobe: List<ClothingItem>
    ): PackingPlan {
        val available = wardrobe.filter { it.laundryStatus == "Available" }
        val tops = available.filter { it.category in listOf("Tops", "Formalwear", "Sportswear") }.take((daysCount / 2 + 1).coerceAtMost(5))
        val bottoms = available.filter { it.category == "Bottoms" }.take(3)
        val shoes = available.filter { it.category == "Shoes" }.take(2)
        val outerwear = available.filter { it.category == "Outerwear" }.take(1)

        val packed = (tops + bottoms + shoes + outerwear).distinctBy { it.id }

        val outfits = mutableListOf<Outfit>()
        for (i in 1..daysCount) {
            val top = tops.getOrNull((i - 1) % tops.size) ?: packed.firstOrNull()
            val bottom = bottoms.getOrNull((i - 1) % bottoms.size) ?: packed.firstOrNull()
            val shoe = shoes.getOrNull((i - 1) % shoes.size) ?: packed.firstOrNull()
            val items = listOfNotNull(top, bottom, shoe)
            outfits.add(
                Outfit(
                    id = "trip_${destination}_day_$i",
                    name = "$destination Day $i Look",
                    itemIds = items.map { it.id },
                    style = "Smart Casual",
                    occasion = activities.firstOrNull() ?: "Travel / Sightseeing",
                    weather = "22°C • Pleasant",
                    explanation = "Lightweight versatile combination packed for $destination.",
                    confidence = 93
                )
            )
        }

        return PackingPlan(
            destination = destination,
            daysCount = daysCount,
            activities = activities,
            packedItemIds = packed.map { it.id },
            generatedOutfits = outfits
        )
    }
}
