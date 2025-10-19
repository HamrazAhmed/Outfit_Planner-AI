package com.example.ai

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.model.ClothingItem
import com.example.model.ManualEvaluationResult
import com.example.model.Outfit
import com.example.model.StyleProfile
import com.example.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

class GeminiAIService : AIClothingAnalyzer, AIOutfitRecommender {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // Gemini 3.5 Flash as standard for multimodal & text reasoning
    private val modelName = "gemini-3.5-flash"
    private val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"

    override suspend fun analyzeImage(
        imageBytes: ByteArray?,
        fallbackCategory: String?
    ): DetectedMetadata = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY" || imageBytes == null) {
            return@withContext fallbackDetection(fallbackCategory)
        }

        try {
            val base64Data = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val prompt = """
                Analyze this clothing item photo. Output strictly a JSON object with the following fields:
                {
                  "category": "Tops" | "Bottoms" | "Shoes" | "Outerwear" | "Accessories" | "Formalwear" | "Sportswear" | "Traditional Wear" | "Other",
                  "subcategory": "e.g. Oxford Shirt, Denim Jeans, Chelsea Boots, Bomber Jacket, etc.",
                  "colors": ["list of detected dominant colors e.g. Navy, White"],
                  "pattern": "Solid" | "Striped" | "Plaid" | "Floral" | "Checked" | "Graphic",
                  "material": "Cotton" | "Linen" | "Wool" | "Denim" | "Leather" | "Silk" | "Polyester",
                  "style": "Casual" | "Smart Casual" | "Formal" | "Minimal" | "Streetwear" | "Classic" | "Sporty" | "Traditional" | "Elegant",
                  "formality": "Low" | "Medium" | "High",
                  "seasons": ["Spring", "Summer", "Fall", "Winter", "All Season"],
                  "occasions": ["University", "Office", "Interview", "Date", "Wedding", "Party", "Casual", "Dinner", "Travel", "Gym", "Outdoor"],
                  "nameSuggestion": "e.g. Slim-fit White Oxford Shirt"
                }
                Output ONLY the JSON object, no markdown, no other text.
            """.trimIndent()

            val jsonBody = JSONObject().apply {
                val contents = JSONArray().apply {
                    val contentObj = JSONObject().apply {
                        val parts = JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                            put(JSONObject().apply {
                                put("inlineData", JSONObject().apply {
                                    put("mimeType", "image/jpeg")
                                    put("data", base64Data)
                                })
                            })
                        }
                        put("parts", parts)
                    }
                    put(contentObj)
                }
                put("contents", contents)
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.2)
                })
            }

            val request = Request.Builder()
                .url("$endpoint?key=$apiKey")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val respString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.w("GeminiAIService", "API error: ${response.code} $respString")
                return@withContext fallbackDetection(fallbackCategory)
            }

            val respJson = JSONObject(respString)
            val candidates = respJson.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text") ?: ""

            val parsed = JSONObject(text.trim())
            val category = parsed.optString("category", fallbackCategory ?: "Tops")
            val subcategory = parsed.optString("subcategory", "Item")
            val colors = mutableListOf<String>()
            val colorsArr = parsed.optJSONArray("colors")
            if (colorsArr != null) {
                for (i in 0 until colorsArr.length()) colors.add(colorsArr.getString(i))
            } else {
                colors.add("Blue")
            }

            val seasons = mutableListOf<String>()
            val seasonsArr = parsed.optJSONArray("seasons")
            if (seasonsArr != null) {
                for (i in 0 until seasonsArr.length()) seasons.add(seasonsArr.getString(i))
            } else {
                seasons.add("All Season")
            }

            val occasions = mutableListOf<String>()
            val occasionsArr = parsed.optJSONArray("occasions")
            if (occasionsArr != null) {
                for (i in 0 until occasionsArr.length()) occasions.add(occasionsArr.getString(i))
            } else {
                occasions.add("Casual")
            }

            DetectedMetadata(
                category = category,
                subcategory = subcategory,
                colors = colors,
                pattern = parsed.optString("pattern", "Solid"),
                material = parsed.optString("material", "Cotton"),
                style = parsed.optString("style", "Smart Casual"),
                formality = parsed.optString("formality", "Medium"),
                seasons = seasons,
                occasions = occasions,
                nameSuggestion = parsed.optString("nameSuggestion", "$subcategory in ${colors.firstOrNull() ?: ""}".trim())
            )
        } catch (e: Exception) {
            Log.e("GeminiAIService", "Failed to analyze image", e)
            fallbackDetection(fallbackCategory)
        }
    }

    private fun fallbackDetection(fallbackCategory: String?): DetectedMetadata {
        val cat = fallbackCategory ?: "Tops"
        val (subcat, name) = when (cat) {
            "Bottoms" -> "Denim Trousers" to "Navy Slim Jeans"
            "Shoes" -> "Sneakers" to "White Leather Sneakers"
            "Outerwear" -> "Light Jacket" to "Casual Bomber Jacket"
            "Accessories" -> "Watch" to "Minimal Silver Watch"
            "Formalwear" -> "Suit Blazer" to "Tailored Navy Blazer"
            "Sportswear" -> "Active Top" to "Athletic Training Tee"
            else -> "Shirt" to "Classic Oxford Shirt"
        }
        return DetectedMetadata(
            category = cat,
            subcategory = subcat,
            colors = listOf("Navy", "White"),
            pattern = "Solid",
            material = "Cotton",
            style = "Smart Casual",
            formality = "Medium",
            seasons = listOf("Spring", "Summer", "Fall"),
            occasions = listOf("University", "Casual", "Office"),
            nameSuggestion = name
        )
    }

    override suspend fun recommendOutfit(
        wardrobe: List<ClothingItem>,
        occasion: String,
        style: String,
        weather: WeatherInfo,
        profile: StyleProfile,
        forcedItemIds: List<String>,
        instruction: String?
    ): Outfit? = withContext(Dispatchers.IO) {
        if (wardrobe.isEmpty()) return@withContext null

        val tops = wardrobe.filter { it.category in listOf("Tops", "Formalwear", "Sportswear") }
        val bottoms = wardrobe.filter { it.category == "Bottoms" }
        val shoes = wardrobe.filter { it.category == "Shoes" }

        // If user has minimal items, allow any combination available
        if (tops.isEmpty() && bottoms.isEmpty() && shoes.isEmpty()) {
            return@withContext Outfit(
                id = UUID.randomUUID().toString(),
                name = "$occasion Outfit",
                itemIds = wardrobe.take(3).map { it.id },
                style = style,
                occasion = occasion,
                weather = "${weather.temperatureCelsius}°C • ${weather.condition}",
                explanation = "A curated combination from your wardrobe tailored for $occasion.",
                confidence = 88
            )
        }

        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY") {
            try {
                val wardrobeSummary = wardrobe.map { item ->
                    JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("category", item.category)
                        put("colors", JSONArray(item.colors))
                        put("style", item.style)
                        put("formality", item.formality)
                        put("seasons", JSONArray(item.seasons))
                        put("wearCount", item.wearCount)
                    }
                }

                val prompt = """
                    You are a personal AI fashion stylist. You must compose an outfit EXCLUSIVELY using the provided user wardrobe items.
                    
                    Wardrobe items:
                    ${JSONArray(wardrobeSummary)}
                    
                    Context:
                    - Occasion: $occasion
                    - Desired Style: $style
                    - Current Weather: ${weather.temperatureCelsius}°C, ${weather.condition}, feels like ${weather.feelsLikeCelsius}°C
                    - User Preferred Styles: ${profile.preferredStyles.joinToString(", ")}
                    - User Preferred Colors: ${profile.preferredColors.joinToString(", ")}
                    - Disliked Colors to avoid: ${profile.dislikedColors.joinToString(", ")}
                    - Forced items (must include if present): ${forcedItemIds.joinToString(", ")}
                    - Additional user tweak: ${instruction ?: "None"}
                    
                    Rules:
                    1. Pick 1 top, 1 bottom, 1 pair of shoes, and optionally 1 outerwear or accessory from the items provided.
                    2. Coordinate colors harmoniously according to classic color theory.
                    3. Output strictly a JSON object:
                    {
                      "name": "Creative name for the outfit",
                      "itemIds": ["id1", "id2", "id3", ...],
                      "confidence": 94,
                      "explanation": "2-sentence styling rationale of why these specific pieces and colors work together for $occasion in ${weather.temperatureCelsius}°C weather."
                    }
                    Output ONLY this JSON object.
                """.trimIndent()

                val jsonBody = JSONObject().apply {
                    val contents = JSONArray().apply {
                        val contentObj = JSONObject().apply {
                            val parts = JSONArray().apply {
                                put(JSONObject().apply { put("text", prompt) })
                            }
                            put("parts", parts)
                        }
                        put(contentObj)
                    }
                    put("contents", contents)
                    put("generationConfig", JSONObject().apply {
                        put("responseMimeType", "application/json")
                        put("temperature", 0.4)
                    })
                }

                val request = Request.Builder()
                    .url("$endpoint?key=$apiKey")
                    .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                val response = client.newCall(request).execute()
                val respString = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val respJson = JSONObject(respString)
                    val text = respJson.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text") ?: ""

                    val parsed = JSONObject(text.trim())
                    val itemIds = mutableListOf<String>()
                    val itemIdsArr = parsed.optJSONArray("itemIds")
                    if (itemIdsArr != null) {
                        for (i in 0 until itemIdsArr.length()) itemIds.add(itemIdsArr.getString(i))
                    }

                    // Validate that all returned IDs actually exist in the user's wardrobe
                    val validIds = itemIds.filter { id -> wardrobe.any { it.id == id } }
                    if (validIds.isNotEmpty()) {
                        return@withContext Outfit(
                            id = UUID.randomUUID().toString(),
                            name = parsed.optString("name", "$style for $occasion"),
                            itemIds = validIds,
                            style = style,
                            occasion = occasion,
                            weather = "${weather.temperatureCelsius}°C • ${weather.condition}",
                            explanation = parsed.optString(
                                "explanation",
                                "Balances silhouette and temperature suitability perfectly."
                            ),
                            confidence = parsed.optInt("confidence", 92)
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w("GeminiAIService", "Falling back to local styling engine: ${e.message}")
            }
        }

        // Local Rule-Based Fashion Engine Fallback (Works 100% Offline)
        return@withContext generateLocalStyling(
            wardrobe = wardrobe,
            occasion = occasion,
            style = style,
            weather = weather,
            profile = profile,
            forcedItemIds = forcedItemIds,
            instruction = instruction
        )
    }

    private fun generateLocalStyling(
        wardrobe: List<ClothingItem>,
        occasion: String,
        style: String,
        weather: WeatherInfo,
        profile: StyleProfile,
        forcedItemIds: List<String>,
        instruction: String?
    ): Outfit {
        val selectedIds = mutableListOf<String>()
        selectedIds.addAll(forcedItemIds.filter { id -> wardrobe.any { it.id == id } })

        val remainingWardrobe = wardrobe.filter { it.id !in selectedIds }
        val tops = remainingWardrobe.filter { it.category in listOf("Tops", "Formalwear", "Sportswear") }
        val bottoms = remainingWardrobe.filter { it.category == "Bottoms" }
        val shoes = remainingWardrobe.filter { it.category == "Shoes" }
        val outerwear = remainingWardrobe.filter { it.category == "Outerwear" }
        val accessories = remainingWardrobe.filter { it.category == "Accessories" }

        // 1. Pick Top if needed
        val hasTop = wardrobe.filter { it.id in selectedIds }.any { it.category in listOf("Tops", "Formalwear", "Sportswear") }
        if (!hasTop && tops.isNotEmpty()) {
            val bestTop = tops.maxByOrNull { item ->
                var score = 10
                if (item.style.equals(style, ignoreCase = true)) score += 20
                if (item.occasions.any { it.equals(occasion, ignoreCase = true) }) score += 15
                if (profile.preferredColors.any { pc -> item.colors.any { it.equals(pc, ignoreCase = true) } }) score += 10
                if (profile.dislikedColors.any { dc -> item.colors.any { it.equals(dc, ignoreCase = true) } }) score -= 15
                // Wear variety penalty: penalize high wear count
                score -= (item.wearCount * 2).coerceAtMost(12)
                score
            } ?: tops.first()
            selectedIds.add(bestTop.id)
        }

        // 2. Pick Bottom if needed
        val hasBottom = wardrobe.filter { it.id in selectedIds }.any { it.category == "Bottoms" }
        if (!hasBottom && bottoms.isNotEmpty()) {
            val bestBottom = bottoms.maxByOrNull { item ->
                var score = 10
                if (item.style.equals(style, ignoreCase = true)) score += 15
                if (item.occasions.any { it.equals(occasion, ignoreCase = true) }) score += 15
                score -= (item.wearCount * 2).coerceAtMost(10)
                score
            } ?: bottoms.first()
            selectedIds.add(bestBottom.id)
        }

        // 3. Pick Shoes if needed
        val hasShoes = wardrobe.filter { it.id in selectedIds }.any { it.category == "Shoes" }
        if (!hasShoes && shoes.isNotEmpty()) {
            val bestShoe = shoes.maxByOrNull { item ->
                var score = 10
                if (item.style.equals(style, ignoreCase = true)) score += 15
                score -= (item.wearCount * 2).coerceAtMost(10)
                score
            } ?: shoes.first()
            selectedIds.add(bestShoe.id)
        }

        // 4. Add outerwear if cold or rainy (< 19C or rain)
        if (weather.temperatureCelsius < 19 || weather.condition.contains("Rain", ignoreCase = true)) {
            val hasOuterwear = wardrobe.filter { it.id in selectedIds }.any { it.category == "Outerwear" }
            if (!hasOuterwear && outerwear.isNotEmpty()) {
                selectedIds.add(outerwear.first().id)
            }
        }

        // 5. Add accessory if available
        if (accessories.isNotEmpty() && selectedIds.size < 4) {
            selectedIds.add(accessories.first().id)
        }

        // If still under 2 items, grab from whatever is available
        if (selectedIds.isEmpty()) {
            selectedIds.addAll(wardrobe.take(2).map { it.id })
        }

        val explanation = when {
            weather.temperatureCelsius < 18 -> "Cozy layering suited for cooler ${weather.temperatureCelsius}°C temperatures, balancing comfort and polished silhouettes for $occasion."
            weather.temperatureCelsius > 26 -> "Breathable fabrics and light color harmony keep you cool and stylish throughout your $occasion."
            else -> "A balanced $style combination with complementary tones, well-proportioned for $occasion."
        }

        return Outfit(
            id = UUID.randomUUID().toString(),
            name = "$style Look for $occasion",
            itemIds = selectedIds,
            style = style,
            occasion = occasion,
            weather = "${weather.temperatureCelsius}°C • ${weather.condition}",
            explanation = explanation,
            confidence = 91
        )
    }

    override suspend fun evaluateManualOutfit(
        items: List<ClothingItem>,
        occasion: String,
        style: String,
        weather: WeatherInfo
    ): ManualEvaluationResult = withContext(Dispatchers.Default) {
        if (items.isEmpty()) {
            return@withContext ManualEvaluationResult(
                colorMatch = "N/A",
                occasionMatch = "Incomplete",
                weatherMatch = "Incomplete",
                styleMatch = "Incomplete",
                overallScore = 0,
                feedback = "Please select at least 2 items to evaluate this outfit."
            )
        }

        // Evaluate color harmony
        val allColors = items.flatMap { it.colors }.distinct()
        val colorMatch = when {
            allColors.size <= 3 -> "Harmonious"
            allColors.size == 4 -> "Vibrant"
            else -> "Eclectic"
        }

        // Evaluate occasion fit
        val matchesOccasion = items.count { it.occasions.any { occ -> occ.equals(occasion, ignoreCase = true) } }
        val occasionMatch = if (matchesOccasion >= items.size / 2) "Suitable" else "Moderate"

        // Evaluate weather fit
        val hasOuterwear = items.any { it.category == "Outerwear" }
        val weatherMatch = if (weather.temperatureCelsius < 18 && !hasOuterwear) {
            "Could use a layer"
        } else {
            "Well Suited"
        }

        // Style score
        val matchesStyle = items.count { it.style.equals(style, ignoreCase = true) }
        val styleMatch = if (matchesStyle >= 1) "Consistent" else "Mixed"

        var score = 75
        if (colorMatch == "Harmonious") score += 10
        if (occasionMatch == "Suitable") score += 8
        if (weatherMatch == "Well Suited") score += 5
        if (styleMatch == "Consistent") score += 4
        val clampedScore = score.coerceIn(60, 98)

        val suggestedFix = when {
            weatherMatch.contains("layer", ignoreCase = true) -> "Add an overshirt or light jacket for ${weather.temperatureCelsius}°C weather."
            styleMatch == "Mixed" -> "Align shoes with $style to unify the outfit's aesthetic."
            colorMatch == "Eclectic" -> "Swap in neutral bottoms (e.g. black, navy, or beige) to ground the palette."
            else -> null
        }

        val feedback = "Great proportion across ${items.size} pieces. The combination holds strong tonal balance for $occasion in ${weather.temperatureCelsius}°C weather."

        ManualEvaluationResult(
            colorMatch = colorMatch,
            occasionMatch = occasionMatch,
            weatherMatch = weatherMatch,
            styleMatch = styleMatch,
            overallScore = clampedScore,
            feedback = feedback,
            suggestedFix = suggestedFix
        )
    }
}
