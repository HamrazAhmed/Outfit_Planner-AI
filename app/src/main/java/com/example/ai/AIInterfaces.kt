package com.example.ai

import com.example.model.ClothingItem
import com.example.model.ManualEvaluationResult
import com.example.model.Outfit
import com.example.model.StyleProfile
import com.example.model.WeatherInfo

data class DetectedMetadata(
    val category: String,
    val subcategory: String,
    val colors: List<String>,
    val pattern: String,
    val material: String,
    val style: String,
    val formality: String,
    val seasons: List<String>,
    val occasions: List<String>,
    val nameSuggestion: String
)

interface AIClothingAnalyzer {
    suspend fun analyzeImage(imageBytes: ByteArray?, fallbackCategory: String?): DetectedMetadata
}

interface AIOutfitRecommender {
    suspend fun recommendOutfit(
        wardrobe: List<ClothingItem>,
        occasion: String,
        style: String,
        weather: WeatherInfo,
        profile: StyleProfile,
        forcedItemIds: List<String> = emptyList(),
        instruction: String? = null
    ): Outfit?

    suspend fun evaluateManualOutfit(
        items: List<ClothingItem>,
        occasion: String,
        style: String,
        weather: WeatherInfo
    ): ManualEvaluationResult
}
