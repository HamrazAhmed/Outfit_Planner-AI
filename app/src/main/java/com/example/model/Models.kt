package com.example.model

data class ClothingItem(
    val id: String,
    val userId: String = "user_default",
    val imagePath: String,
    val thumbnailPath: String = "",
    val name: String,
    val category: String, // Tops, Bottoms, Shoes, Outerwear, Accessories, Formalwear, Sportswear, Traditional Wear, Other
    val subcategory: String = "",
    val colors: List<String> = emptyList(),
    val pattern: String = "Solid",
    val material: String = "Cotton",
    val style: String = "Smart Casual", // Casual, Smart Casual, Formal, Minimal, Streetwear, Classic, Sporty, Traditional, Elegant
    val formality: String = "Medium", // Low, Medium, High
    val seasons: List<String> = listOf("All Season"), // Spring, Summer, Fall, Winter, All Season
    val occasions: List<String> = listOf("Casual"), // University, Office, Interview, Date, Wedding, Party, Casual, Dinner, Travel, Gym, Outdoor, Formal Event
    val brand: String = "",
    val notes: String = "",
    val favorite: Boolean = false,
    val wearCount: Int = 0,
    val lastWorn: Long? = null,
    val dateAdded: Long = System.currentTimeMillis(),
    val active: Boolean = true,
    // Availability & Real-world metadata
    val laundryStatus: String = "Available", // Available, In Laundry, Dry Cleaning, Stored
    val purchasePrice: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Outfit(
    val id: String,
    val userId: String = "user_default",
    val name: String,
    val itemIds: List<String>,
    val style: String,
    val occasion: String,
    val weather: String, // e.g. "24°C • Partly Cloudy"
    val explanation: String = "",
    val confidence: Int = 90,
    val favorite: Boolean = false,
    val worn: Boolean = false,
    val reservedEventName: String? = null, // e.g. "Wedding (Oct 20)"
    val plannedDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class OutfitHistory(
    val id: String,
    val outfitId: String,
    val outfitName: String,
    val itemIds: List<String>,
    val date: Long = System.currentTimeMillis(),
    val occasion: String,
    val weather: String,
    val rating: String = "", // "Loved it", "Good", "Okay", "Didn't like it"
    val notes: String = ""
)

data class StyleProfile(
    val id: String = "profile_default",
    val preferredStyles: List<String> = listOf("Smart Casual", "Minimal", "Casual"),
    val preferredColors: List<String> = listOf("White", "Black", "Navy", "Beige"),
    val dislikedColors: List<String> = listOf("Neon Green", "Hot Pink"),
    val preferredFormality: String = "Medium", // Low, Medium, High
    val comfortPreference: String = "High" // High, Balanced, Aesthetic First
)

data class UserSession(
    val id: String = "user_default",
    val email: String = "user@example.com",
    val displayName: String = "User",
    val photoUrl: String = "",
    val isSignedIn: Boolean = true
)

data class WeatherInfo(
    val temperatureCelsius: Int = 24,
    val condition: String = "Partly Cloudy",
    val feelsLikeCelsius: Int = 25,
    val humidity: Int = 45,
    val city: String = "San Francisco"
)

data class ManualEvaluationResult(
    val colorMatch: String,
    val occasionMatch: String,
    val weatherMatch: String,
    val styleMatch: String,
    val overallScore: Int,
    val feedback: String,
    val suggestedFix: String? = null
)

data class WardrobeAnalytics(
    val totalItems: Int,
    val totalWornTimes: Int,
    val utilizationPercentage: Int,
    val mostWornItem: ClothingItem?,
    val neglectedItems: List<ClothingItem>,
    val styleDistribution: Map<String, Int>,
    val colorDistribution: Map<String, Int>,
    val totalPossibleOutfits: Int
)

data class WardrobeGap(
    val title: String,
    val description: String,
    val potentialOutfitsUnlocked: Int,
    val recommendedItemName: String
)

data class PackingPlan(
    val destination: String,
    val daysCount: Int,
    val activities: List<String>,
    val packedItemIds: List<String>,
    val generatedOutfits: List<Outfit>
)
