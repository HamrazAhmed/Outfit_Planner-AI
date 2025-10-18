package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.*
import com.example.model.*
import com.example.util.SampleWardrobeGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "user_settings")

class WardrobeRepository(
    private val context: Context,
    private val dao: WardrobeDao
) {
    private val KEY_APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    private val KEY_PIN_CODE = stringPreferencesKey("pin_code")
    private val KEY_USER_SIGNED_IN = booleanPreferencesKey("user_signed_in")
    private val KEY_USER_NAME = stringPreferencesKey("user_name")
    private val KEY_CITY = stringPreferencesKey("user_city")
    private val KEY_INITIALIZED = booleanPreferencesKey("db_initialized_sample")

    val isAppLockEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_APP_LOCK_ENABLED] ?: false }
    val savedPinCode: Flow<String> = context.dataStore.data.map { it[KEY_PIN_CODE] ?: "1234" }
    val userSession: Flow<UserSession> = context.dataStore.data.map {
        UserSession(
            displayName = it[KEY_USER_NAME] ?: "User",
            isSignedIn = it[KEY_USER_SIGNED_IN] ?: true
        )
    }
    val userCity: Flow<String> = context.dataStore.data.map { it[KEY_CITY] ?: "San Francisco" }

    suspend fun setAppLock(enabled: Boolean, pin: String = "1234") {
        context.dataStore.edit {
            it[KEY_APP_LOCK_ENABLED] = enabled
            it[KEY_PIN_CODE] = pin
        }
    }

    suspend fun setCity(city: String) {
        context.dataStore.edit { it[KEY_CITY] = city }
    }

    suspend fun setSignedIn(signedIn: Boolean) {
        context.dataStore.edit { it[KEY_USER_SIGNED_IN] = signedIn }
    }

    suspend fun initializeIfEmpty() {
        val prefs = context.dataStore.data.first()
        val alreadyInit = prefs[KEY_INITIALIZED] ?: false
        if (!alreadyInit) {
            val samples = SampleWardrobeGenerator.createInitialSampleItems(context)
            dao.insertAllClothingItems(samples.map { it.toEntity() })
            // Create a default Today's Pick outfit
            val pickOutfit = OutfitEntity(
                id = "sample_pick_1",
                userId = "user_default",
                name = "University Smart Casual",
                itemIdsJson = JSONArray(listOf("item_1", "item_2", "item_3", "item_6")).toString(),
                style = "Smart Casual",
                occasion = "University",
                weather = "24°C • Partly Cloudy",
                explanation = "Light colors balance the warm afternoon while black chinos and clean sneakers keep the aesthetic sharp and functional.",
                confidence = 94,
                favorite = true,
                worn = false,
                createdAt = System.currentTimeMillis()
            )
            dao.insertOutfit(pickOutfit)

            context.dataStore.edit { it[KEY_INITIALIZED] = true }
        }
    }

    val clothingItems: Flow<List<ClothingItem>> = dao.getAllClothingItems().map { list ->
        list.map { it.toDomain() }
    }

    val outfits: Flow<List<Outfit>> = dao.getAllOutfits().map { list ->
        list.map { it.toDomain() }
    }

    val history: Flow<List<OutfitHistory>> = dao.getAllHistory().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun addClothingItem(item: ClothingItem) {
        dao.insertClothingItem(item.toEntity())
    }

    suspend fun updateClothingItem(item: ClothingItem) {
        dao.updateClothingItem(item.toEntity())
    }

    suspend fun toggleItemFavorite(id: String, favorite: Boolean) {
        dao.updateFavorite(id, favorite)
    }

    suspend fun updateLaundryStatus(id: String, status: String) {
        dao.updateLaundryStatus(id, status)
    }

    suspend fun deleteClothingItem(id: String) {
        dao.deleteClothingItem(id)
    }

    suspend fun saveOutfit(outfit: Outfit) {
        dao.insertOutfit(outfit.toEntity())
    }

    suspend fun toggleOutfitFavorite(id: String, favorite: Boolean) {
        dao.updateOutfitFavorite(id, favorite)
    }

    suspend fun updateOutfitEvent(id: String, eventName: String?, date: Long?) {
        dao.updateOutfitEvent(id, eventName, date)
    }

    suspend fun markOutfitWorn(outfit: Outfit) {
        dao.markOutfitWorn(outfit.id)
        val now = System.currentTimeMillis()
        outfit.itemIds.forEach { itemId ->
            dao.recordWear(itemId, now)
        }
        val historyEntry = OutfitHistoryEntity(
            id = UUID.randomUUID().toString(),
            outfitId = outfit.id,
            outfitName = outfit.name,
            itemIdsJson = JSONArray(outfit.itemIds).toString(),
            date = now,
            occasion = outfit.occasion,
            weather = outfit.weather,
            rating = "Loved it",
            notes = "Worn on ${java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault()).format(java.util.Date(now))}"
        )
        dao.insertHistory(historyEntry)
    }

    suspend fun updateHistoryFeedback(historyId: String, rating: String, notes: String) {
        dao.updateHistoryFeedback(historyId, rating, notes)
    }

    suspend fun clearAllData() {
        dao.clearAllClothingItems()
        dao.clearAllOutfits()
        dao.clearAllHistory()
        context.dataStore.edit {
            it.clear()
        }
    }

    private fun ClothingItem.toEntity(): ClothingItemEntity {
        return ClothingItemEntity(
            id = id,
            userId = userId,
            imagePath = imagePath,
            thumbnailPath = thumbnailPath,
            name = name,
            category = category,
            subcategory = subcategory,
            colorsJson = JSONArray(colors).toString(),
            pattern = pattern,
            material = material,
            style = style,
            formality = formality,
            seasonsJson = JSONArray(seasons).toString(),
            occasionsJson = JSONArray(occasions).toString(),
            brand = brand,
            notes = notes,
            favorite = favorite,
            wearCount = wearCount,
            lastWorn = lastWorn,
            dateAdded = dateAdded,
            active = active,
            laundryStatus = laundryStatus,
            purchasePrice = purchasePrice,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun ClothingItemEntity.toDomain(): ClothingItem {
        val colorsList = mutableListOf<String>()
        try {
            val arr = JSONArray(colorsJson)
            for (i in 0 until arr.length()) colorsList.add(arr.getString(i))
        } catch (_: Exception) {}

        val seasonsList = mutableListOf<String>()
        try {
            val arr = JSONArray(seasonsJson)
            for (i in 0 until arr.length()) seasonsList.add(arr.getString(i))
        } catch (_: Exception) {}

        val occasionsList = mutableListOf<String>()
        try {
            val arr = JSONArray(occasionsJson)
            for (i in 0 until arr.length()) occasionsList.add(arr.getString(i))
        } catch (_: Exception) {}

        return ClothingItem(
            id = id,
            userId = userId,
            imagePath = imagePath,
            thumbnailPath = thumbnailPath,
            name = name,
            category = category,
            subcategory = subcategory,
            colors = colorsList,
            pattern = pattern,
            material = material,
            style = style,
            formality = formality,
            seasons = seasonsList,
            occasions = occasionsList,
            brand = brand,
            notes = notes,
            favorite = favorite,
            wearCount = wearCount,
            lastWorn = lastWorn,
            dateAdded = dateAdded,
            active = active,
            laundryStatus = laundryStatus,
            purchasePrice = purchasePrice,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun Outfit.toEntity(): OutfitEntity {
        return OutfitEntity(
            id = id,
            userId = userId,
            name = name,
            itemIdsJson = JSONArray(itemIds).toString(),
            style = style,
            occasion = occasion,
            weather = weather,
            explanation = explanation,
            confidence = confidence,
            favorite = favorite,
            worn = worn,
            reservedEventName = reservedEventName,
            plannedDate = plannedDate,
            createdAt = createdAt
        )
    }

    private fun OutfitEntity.toDomain(): Outfit {
        val ids = mutableListOf<String>()
        try {
            val arr = JSONArray(itemIdsJson)
            for (i in 0 until arr.length()) ids.add(arr.getString(i))
        } catch (_: Exception) {}

        return Outfit(
            id = id,
            userId = userId,
            name = name,
            itemIds = ids,
            style = style,
            occasion = occasion,
            weather = weather,
            explanation = explanation,
            confidence = confidence,
            favorite = favorite,
            worn = worn,
            reservedEventName = reservedEventName,
            plannedDate = plannedDate,
            createdAt = createdAt
        )
    }

    private fun OutfitHistoryEntity.toDomain(): OutfitHistory {
        val ids = mutableListOf<String>()
        try {
            val arr = JSONArray(itemIdsJson)
            for (i in 0 until arr.length()) ids.add(arr.getString(i))
        } catch (_: Exception) {}

        return OutfitHistory(
            id = id,
            outfitId = outfitId,
            outfitName = outfitName,
            itemIds = ids,
            date = date,
            occasion = occasion,
            weather = weather,
            rating = rating,
            notes = notes
        )
    }
}
