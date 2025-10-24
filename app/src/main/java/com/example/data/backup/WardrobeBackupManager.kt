package com.example.data.backup

import android.content.Context
import android.util.Base64
import com.example.data.drive.GoogleDriveSyncManager
import com.example.data.local.ClothingItemEntity
import com.example.data.local.OutfitEntity
import com.example.data.local.OutfitHistoryEntity
import com.example.data.local.WardrobeDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object WardrobeBackupManager {

    suspend fun createEncryptedBackup(dao: WardrobeDao, passphrase: String): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "AI Outfit Planner")
        root.put("version", 1)
        root.put("timestamp", System.currentTimeMillis())

        val clothing = dao.getAllClothingItems().first()
        val cArray = JSONArray()
        for (c in clothing) {
            val obj = JSONObject().apply {
                put("id", c.id)
                put("userId", c.userId)
                put("imagePath", c.imagePath)
                put("thumbnailPath", c.thumbnailPath)
                put("name", c.name)
                put("category", c.category)
                put("subcategory", c.subcategory)
                put("colorsJson", c.colorsJson)
                put("pattern", c.pattern)
                put("material", c.material)
                put("style", c.style)
                put("formality", c.formality)
                put("seasonsJson", c.seasonsJson)
                put("occasionsJson", c.occasionsJson)
                put("brand", c.brand)
                put("notes", c.notes)
                put("favorite", c.favorite)
                put("wearCount", c.wearCount)
                put("lastWorn", c.lastWorn ?: 0L)
                put("dateAdded", c.dateAdded)
                put("active", c.active)
                put("laundryStatus", c.laundryStatus)
                put("purchasePrice", c.purchasePrice)
                put("createdAt", c.createdAt)
                put("updatedAt", c.updatedAt)
            }
            cArray.put(obj)
        }
        root.put("clothing_items", cArray)

        val outfits = dao.getAllOutfits().first()
        val oArray = JSONArray()
        for (o in outfits) {
            val obj = JSONObject().apply {
                put("id", o.id)
                put("userId", o.userId)
                put("name", o.name)
                put("itemIdsJson", o.itemIdsJson)
                put("style", o.style)
                put("occasion", o.occasion)
                put("weather", o.weather)
                put("explanation", o.explanation)
                put("confidence", o.confidence)
                put("favorite", o.favorite)
                put("worn", o.worn)
                put("reservedEventName", o.reservedEventName ?: "")
                put("plannedDate", o.plannedDate ?: 0L)
                put("createdAt", o.createdAt)
            }
            oArray.put(obj)
        }
        root.put("outfits", oArray)

        val history = dao.getAllHistory().first()
        val hArray = JSONArray()
        for (h in history) {
            val obj = JSONObject().apply {
                put("id", h.id)
                put("outfitId", h.outfitId)
                put("outfitName", h.outfitName)
                put("itemIdsJson", h.itemIdsJson)
                put("date", h.date)
                put("occasion", h.occasion)
                put("weather", h.weather)
                put("rating", h.rating)
                put("notes", h.notes)
            }
            hArray.put(obj)
        }
        root.put("outfit_history", hArray)

        val plainBytes = root.toString(2).toByteArray(Charsets.UTF_8)

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)

        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 600000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val secretKey = SecretKeySpec(keyBytes, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainBytes)

        val totalBytes = ByteArray(4 + 16 + 12 + ciphertext.size)
        System.arraycopy("OPBK".toByteArray(Charsets.US_ASCII), 0, totalBytes, 0, 4)
        System.arraycopy(salt, 0, totalBytes, 4, 16)
        System.arraycopy(iv, 0, totalBytes, 20, 12)
        System.arraycopy(ciphertext, 0, totalBytes, 32, ciphertext.size)

        Base64.encodeToString(totalBytes, Base64.NO_WRAP)
    }

    suspend fun restoreFromEncryptedBackup(
        dao: WardrobeDao,
        passphrase: String,
        base64Payload: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = Base64.decode(base64Payload.trim(), Base64.NO_WRAP)
            if (rawBytes.size < 32) {
                return@withContext Result.failure(IllegalArgumentException("Backup payload is too short or corrupted."))
            }

            val magic = String(rawBytes.copyOfRange(0, 4), Charsets.US_ASCII)
            if (magic != "OPBK") {
                return@withContext Result.failure(IllegalArgumentException("Invalid file header: not a valid Outfit Planner backup."))
            }

            val salt = rawBytes.copyOfRange(4, 20)
            val iv = rawBytes.copyOfRange(20, 32)
            val ciphertext = rawBytes.copyOfRange(32, rawBytes.size)

            val spec = PBEKeySpec(passphrase.toCharArray(), salt, 600000, 256)
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            val secretKey = SecretKeySpec(keyBytes, "AES")

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            val plainBytes = cipher.doFinal(ciphertext)

            val jsonStr = String(plainBytes, Charsets.UTF_8)
            val root = JSONObject(jsonStr)

            var restoredCount = 0

            val cArray = root.optJSONArray("clothing_items")
            if (cArray != null) {
                for (i in 0 until cArray.length()) {
                    val obj = cArray.getJSONObject(i)
                    val item = ClothingItemEntity(
                        id = obj.getString("id"),
                        userId = obj.optString("userId", "user_default"),
                        imagePath = obj.optString("imagePath", ""),
                        thumbnailPath = obj.optString("thumbnailPath", ""),
                        name = obj.optString("name", "Item"),
                        category = obj.optString("category", "Top"),
                        subcategory = obj.optString("subcategory", "T-Shirt"),
                        colorsJson = obj.optString("colorsJson", "[]"),
                        pattern = obj.optString("pattern", "Solid"),
                        material = obj.optString("material", "Cotton"),
                        style = obj.optString("style", "Casual"),
                        formality = obj.optString("formality", "Casual"),
                        seasonsJson = obj.optString("seasonsJson", "[]"),
                        occasionsJson = obj.optString("occasionsJson", "[]"),
                        brand = obj.optString("brand", ""),
                        notes = obj.optString("notes", ""),
                        favorite = obj.optBoolean("favorite", false),
                        wearCount = obj.optInt("wearCount", 0),
                        lastWorn = if (obj.optLong("lastWorn", 0L) > 0) obj.optLong("lastWorn") else null,
                        dateAdded = obj.optLong("dateAdded", System.currentTimeMillis()),
                        active = obj.optBoolean("active", true),
                        laundryStatus = obj.optString("laundryStatus", "Available"),
                        purchasePrice = obj.optDouble("purchasePrice", 0.0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                    dao.insertClothingItem(item)
                    restoredCount++
                }
            }

            val oArray = root.optJSONArray("outfits")
            if (oArray != null) {
                for (i in 0 until oArray.length()) {
                    val obj = oArray.getJSONObject(i)
                    val outfit = OutfitEntity(
                        id = obj.getString("id"),
                        userId = obj.optString("userId", "user_default"),
                        name = obj.optString("name", "Outfit"),
                        itemIdsJson = obj.optString("itemIdsJson", "[]"),
                        style = obj.optString("style", "Casual"),
                        occasion = obj.optString("occasion", "Everyday"),
                        weather = obj.optString("weather", ""),
                        explanation = obj.optString("explanation", ""),
                        confidence = obj.optInt("confidence", 90),
                        favorite = obj.optBoolean("favorite", false),
                        worn = obj.optBoolean("worn", false),
                        reservedEventName = obj.optString("reservedEventName").ifEmpty { null },
                        plannedDate = if (obj.optLong("plannedDate", 0L) > 0) obj.optLong("plannedDate") else null,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                    dao.insertOutfit(outfit)
                    restoredCount++
                }
            }

            val hArray = root.optJSONArray("outfit_history")
            if (hArray != null) {
                for (i in 0 until hArray.length()) {
                    val obj = hArray.getJSONObject(i)
                    val hist = OutfitHistoryEntity(
                        id = obj.getString("id"),
                        outfitId = obj.optString("outfitId", ""),
                        outfitName = obj.optString("outfitName", "History"),
                        itemIdsJson = obj.optString("itemIdsJson", "[]"),
                        date = obj.optLong("date", System.currentTimeMillis()),
                        occasion = obj.optString("occasion", ""),
                        weather = obj.optString("weather", ""),
                        rating = obj.optString("rating", "Good"),
                        notes = obj.optString("notes", "")
                    )
                    dao.insertHistory(hist)
                    restoredCount++
                }
            }

            Result.success(restoredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushToGoogleDrive(
        context: Context,
        dao: WardrobeDao,
        passphrase: String,
        accessToken: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base64Payload = createEncryptedBackup(dao, passphrase)
            val driveManager = GoogleDriveSyncManager(context)
            driveManager.uploadToGoogleDrive(base64Payload, accessToken)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromGoogleDrive(
        context: Context,
        dao: WardrobeDao,
        passphrase: String,
        accessToken: String?
    ): Result<Int> = withContext(Dispatchers.IO) {
        val driveManager = GoogleDriveSyncManager(context)
        val downloadRes = driveManager.downloadFromGoogleDrive(accessToken)
        if (downloadRes.isFailure) {
            return@withContext Result.failure(downloadRes.exceptionOrNull() ?: Exception("Failed to download from Drive"))
        }
        val base64Payload = downloadRes.getOrThrow()
        restoreFromEncryptedBackup(dao, passphrase, base64Payload)
    }
}
