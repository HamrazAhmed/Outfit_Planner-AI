package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WardrobeDao {
    @Query("SELECT * FROM clothing_items WHERE active = 1 ORDER BY dateAdded DESC")
    fun getAllClothingItems(): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE id = :id LIMIT 1")
    suspend fun getClothingItemById(id: String): ClothingItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClothingItem(item: ClothingItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllClothingItems(items: List<ClothingItemEntity>)

    @Update
    suspend fun updateClothingItem(item: ClothingItemEntity)

    @Query("UPDATE clothing_items SET favorite = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: String, favorite: Boolean)

    @Query("UPDATE clothing_items SET laundryStatus = :status WHERE id = :id")
    suspend fun updateLaundryStatus(id: String, status: String)

    @Query("UPDATE clothing_items SET wearCount = wearCount + 1, lastWorn = :timestamp WHERE id = :id")
    suspend fun recordWear(id: String, timestamp: Long)

    @Query("DELETE FROM clothing_items WHERE id = :id")
    suspend fun deleteClothingItem(id: String)

    @Query("DELETE FROM clothing_items")
    suspend fun clearAllClothingItems()

    // Outfits
    @Query("SELECT * FROM outfits ORDER BY createdAt DESC")
    fun getAllOutfits(): Flow<List<OutfitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutfit(outfit: OutfitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllOutfits(outfits: List<OutfitEntity>)

    @Query("UPDATE outfits SET favorite = :favorite WHERE id = :id")
    suspend fun updateOutfitFavorite(id: String, favorite: Boolean)

    @Query("UPDATE outfits SET worn = 1 WHERE id = :id")
    suspend fun markOutfitWorn(id: String)

    @Query("UPDATE outfits SET reservedEventName = :eventName, plannedDate = :date WHERE id = :id")
    suspend fun updateOutfitEvent(id: String, eventName: String?, date: Long?)

    @Query("DELETE FROM outfits WHERE id = :id")
    suspend fun deleteOutfit(id: String)

    @Query("DELETE FROM outfits")
    suspend fun clearAllOutfits()

    // Outfit History
    @Query("SELECT * FROM outfit_history ORDER BY date DESC")
    fun getAllHistory(): Flow<List<OutfitHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: OutfitHistoryEntity)

    @Query("UPDATE outfit_history SET rating = :rating, notes = :notes WHERE id = :id")
    suspend fun updateHistoryFeedback(id: String, rating: String, notes: String)

    @Query("DELETE FROM outfit_history")
    suspend fun clearAllHistory()
}
