package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clothing_items")
data class ClothingItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val imagePath: String,
    val thumbnailPath: String,
    val name: String,
    val category: String,
    val subcategory: String,
    val colorsJson: String,
    val pattern: String,
    val material: String,
    val style: String,
    val formality: String,
    val seasonsJson: String,
    val occasionsJson: String,
    val brand: String,
    val notes: String,
    val favorite: Boolean,
    val wearCount: Int,
    val lastWorn: Long?,
    val dateAdded: Long,
    val active: Boolean,
    val laundryStatus: String = "Available",
    val purchasePrice: Double = 0.0,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "outfits")
data class OutfitEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val itemIdsJson: String,
    val style: String,
    val occasion: String,
    val weather: String,
    val explanation: String,
    val confidence: Int,
    val favorite: Boolean,
    val worn: Boolean,
    val reservedEventName: String? = null,
    val plannedDate: Long? = null,
    val createdAt: Long
)

@Entity(tableName = "outfit_history")
data class OutfitHistoryEntity(
    @PrimaryKey val id: String,
    val outfitId: String,
    val outfitName: String,
    val itemIdsJson: String,
    val date: Long,
    val occasion: String,
    val weather: String,
    val rating: String,
    val notes: String
)
