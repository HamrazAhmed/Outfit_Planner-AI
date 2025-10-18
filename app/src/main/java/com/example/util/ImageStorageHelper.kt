package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {

    suspend fun saveImageFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        val filename = "clothing_${UUID.randomUUID()}.jpg"
        val file = File(context.filesDir, filename)
        val outputStream = FileOutputStream(file)

        // Compress to maintain quick loading without excessive disk space
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        outputStream.flush()
        outputStream.close()

        file.absolutePath
    }

    suspend fun saveSampleBitmap(context: Context, bitmap: Bitmap, namePrefix: String): String = withContext(Dispatchers.IO) {
        val filename = "${namePrefix}_${UUID.randomUUID()}.jpg"
        val file = File(context.filesDir, filename)
        val outputStream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        outputStream.flush()
        outputStream.close()
        file.absolutePath
    }

    suspend fun getBytesFromPath(filePath: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (file.exists()) {
                file.readBytes()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
