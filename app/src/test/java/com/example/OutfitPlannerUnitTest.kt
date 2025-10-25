package com.example

import com.example.ai.GeminiAIService
import com.example.model.ClothingItem
import com.example.model.StyleProfile
import com.example.model.WeatherInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OutfitPlannerUnitTest {

    @Test
    fun testOfflineRecommendationEngine() = runBlocking {
        val aiService = GeminiAIService()
        val wardrobe = listOf(
            ClothingItem(
                id = "1",
                name = "White Shirt",
                category = "Tops",
                style = "Smart Casual",
                occasions = listOf("University", "Office"),
                colors = listOf("White"),
                imagePath = ""
            ),
            ClothingItem(
                id = "2",
                name = "Black Chinos",
                category = "Bottoms",
                style = "Smart Casual",
                occasions = listOf("University"),
                colors = listOf("Black"),
                imagePath = ""
            ),
            ClothingItem(
                id = "3",
                name = "White Sneakers",
                category = "Shoes",
                style = "Smart Casual",
                occasions = listOf("University"),
                colors = listOf("White"),
                imagePath = ""
            )
        )

        val weather = WeatherInfo(temperatureCelsius = 22, condition = "Sunny")
        val profile = StyleProfile()

        val recommendation = aiService.recommendOutfit(
            wardrobe = wardrobe,
            occasion = "University",
            style = "Smart Casual",
            weather = weather,
            profile = profile
        )

        assertNotNull(recommendation)
        assertTrue(recommendation!!.itemIds.isNotEmpty())
        assertEquals("Smart Casual", recommendation.style)
        assertEquals("University", recommendation.occasion)
        assertTrue(recommendation.confidence >= 80)
    }

    @Test
    fun testManualEvaluationEngine() = runBlocking {
        val aiService = GeminiAIService()
        val items = listOf(
            ClothingItem(
                id = "1",
                name = "White Shirt",
                category = "Tops",
                style = "Smart Casual",
                occasions = listOf("University"),
                colors = listOf("White"),
                imagePath = ""
            ),
            ClothingItem(
                id = "2",
                name = "Black Chinos",
                category = "Bottoms",
                style = "Smart Casual",
                occasions = listOf("University"),
                colors = listOf("Black"),
                imagePath = ""
            )
        )

        val weather = WeatherInfo(temperatureCelsius = 20, condition = "Clear")
        val evaluation = aiService.evaluateManualOutfit(
            items = items,
            occasion = "University",
            style = "Smart Casual",
            weather = weather
        )

        assertNotNull(evaluation)
        assertTrue(evaluation.overallScore > 60)
        assertFalse(evaluation.feedback.isBlank())
    }
}
