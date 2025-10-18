package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.model.ClothingItem
import java.util.UUID

object SampleWardrobeGenerator {

    suspend fun createInitialSampleItems(context: Context): List<ClothingItem> {
        val items = mutableListOf<ClothingItem>()

        // 1. Classic White Oxford Shirt (Tops)
        val shirtBitmap = createGarmentGraphic(
            garmentType = "shirt",
            primaryColor = Color.parseColor("#F8F9FA"),
            accentColor = Color.parseColor("#CED4DA"),
            bgColor = Color.parseColor("#E9ECEF")
        )
        val shirtPath = ImageStorageHelper.saveSampleBitmap(context, shirtBitmap, "sample_shirt")
        items.add(
            ClothingItem(
                id = "item_1",
                name = "White Oxford Shirt",
                category = "Tops",
                subcategory = "Oxford Shirt",
                colors = listOf("White"),
                pattern = "Solid",
                material = "Cotton",
                style = "Smart Casual",
                formality = "Medium",
                seasons = listOf("Spring", "Summer", "Fall", "All Season"),
                occasions = listOf("University", "Office", "Interview", "Date", "Casual"),
                imagePath = shirtPath,
                favorite = true,
                wearCount = 4
            )
        )

        // 2. Black Straight Chinos (Bottoms)
        val pantsBitmap = createGarmentGraphic(
            garmentType = "pants",
            primaryColor = Color.parseColor("#212529"),
            accentColor = Color.parseColor("#343A40"),
            bgColor = Color.parseColor("#E9ECEF")
        )
        val pantsPath = ImageStorageHelper.saveSampleBitmap(context, pantsBitmap, "sample_pants")
        items.add(
            ClothingItem(
                id = "item_2",
                name = "Black Straight Chinos",
                category = "Bottoms",
                subcategory = "Chinos",
                colors = listOf("Black"),
                pattern = "Solid",
                material = "Cotton Twill",
                style = "Smart Casual",
                formality = "Medium",
                seasons = listOf("All Season"),
                occasions = listOf("University", "Office", "Dinner", "Date", "Casual"),
                imagePath = pantsPath,
                favorite = true,
                wearCount = 6
            )
        )

        // 3. Clean White Minimal Sneakers (Shoes)
        val shoesBitmap = createGarmentGraphic(
            garmentType = "shoes",
            primaryColor = Color.parseColor("#F1F3F5"),
            accentColor = Color.parseColor("#ADB5BD"),
            bgColor = Color.parseColor("#E9ECEF")
        )
        val shoesPath = ImageStorageHelper.saveSampleBitmap(context, shoesBitmap, "sample_shoes")
        items.add(
            ClothingItem(
                id = "item_3",
                name = "White Leather Sneakers",
                category = "Shoes",
                subcategory = "Sneakers",
                colors = listOf("White"),
                pattern = "Solid",
                material = "Leather",
                style = "Smart Casual",
                formality = "Medium",
                seasons = listOf("Spring", "Summer", "Fall", "All Season"),
                occasions = listOf("University", "Casual", "Travel", "Outdoor"),
                imagePath = shoesPath,
                favorite = true,
                wearCount = 5
            )
        )

        // 4. Navy Wool Overcoat (Outerwear)
        val coatBitmap = createGarmentGraphic(
            garmentType = "coat",
            primaryColor = Color.parseColor("#1B2A4A"),
            accentColor = Color.parseColor("#0F1A30"),
            bgColor = Color.parseColor("#E9ECEF")
        )
        val coatPath = ImageStorageHelper.saveSampleBitmap(context, coatBitmap, "sample_coat")
        items.add(
            ClothingItem(
                id = "item_4",
                name = "Navy Tailored Overcoat",
                category = "Outerwear",
                subcategory = "Overcoat",
                colors = listOf("Navy"),
                pattern = "Solid",
                material = "Wool Blend",
                style = "Formal",
                formality = "High",
                seasons = listOf("Fall", "Winter"),
                occasions = listOf("Office", "Dinner", "Interview", "Date"),
                imagePath = coatPath,
                favorite = false,
                wearCount = 2
            )
        )

        // 5. Classic Charcoal Crewneck Knit (Tops)
        val sweaterBitmap = createGarmentGraphic(
            garmentType = "shirt",
            primaryColor = Color.parseColor("#495057"),
            accentColor = Color.parseColor("#6C757D"),
            bgColor = Color.parseColor("#E9ECEF")
        )
        val sweaterPath = ImageStorageHelper.saveSampleBitmap(context, sweaterBitmap, "sample_knit")
        items.add(
            ClothingItem(
                id = "item_5",
                name = "Charcoal Merino Knit",
                category = "Tops",
                subcategory = "Sweater",
                colors = listOf("Charcoal", "Grey"),
                pattern = "Solid",
                material = "Merino Wool",
                style = "Minimal",
                formality = "Medium",
                seasons = listOf("Fall", "Winter", "Spring"),
                occasions = listOf("University", "Office", "Casual"),
                imagePath = sweaterPath,
                favorite = false,
                wearCount = 1
            )
        )

        // 6. Minimal Silver Chrono Watch (Accessories)
        val watchBitmap = createGarmentGraphic(
            garmentType = "watch",
            primaryColor = Color.parseColor("#CED4DA"),
            accentColor = Color.parseColor("#212529"),
            bgColor = Color.parseColor("#E9ECEF")
        )
        val watchPath = ImageStorageHelper.saveSampleBitmap(context, watchBitmap, "sample_watch")
        items.add(
            ClothingItem(
                id = "item_6",
                name = "Minimalist Steel Watch",
                category = "Accessories",
                subcategory = "Watch",
                colors = listOf("Silver", "Black"),
                pattern = "Solid",
                material = "Stainless Steel",
                style = "Minimal",
                formality = "High",
                seasons = listOf("All Season"),
                occasions = listOf("University", "Office", "Date", "Dinner", "Wedding"),
                imagePath = watchPath,
                favorite = true,
                wearCount = 7
            )
        )

        return items
    }

    private fun createGarmentGraphic(
        garmentType: String,
        primaryColor: Int,
        accentColor: Int,
        bgColor: Int
    ): Bitmap {
        val width = 480
        val height = 480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background studio backdrop
        val bgPaint = Paint().apply {
            color = bgColor
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Soft backdrop studio oval
        val ovalPaint = Paint().apply {
            color = Color.parseColor("#DEE2E6")
            isAntiAlias = true
        }
        canvas.drawOval(RectF(60f, 320f, 420f, 440f), ovalPaint)

        val fillPaint = Paint().apply {
            color = primaryColor
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        val strokePaint = Paint().apply {
            color = accentColor
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }

        val path = Path()

        when (garmentType) {
            "shirt" -> {
                // Collar and torso
                path.moveTo(180f, 100f)
                path.lineTo(240f, 130f)
                path.lineTo(300f, 100f)
                path.lineTo(380f, 150f)
                path.lineTo(340f, 210f)
                path.lineTo(310f, 190f)
                path.lineTo(310f, 380f)
                path.lineTo(170f, 380f)
                path.lineTo(170f, 190f)
                path.lineTo(140f, 210f)
                path.lineTo(100f, 150f)
                path.close()
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
                // Placket line
                canvas.drawLine(240f, 130f, 240f, 380f, strokePaint)
            }
            "pants" -> {
                path.moveTo(160f, 100f)
                path.lineTo(320f, 100f)
                path.lineTo(310f, 390f)
                path.lineTo(255f, 390f)
                path.lineTo(240f, 220f)
                path.lineTo(225f, 390f)
                path.lineTo(170f, 390f)
                path.close()
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
            "shoes" -> {
                // Low-top sneaker silhouette
                val sneaker = RectF(100f, 220f, 380f, 340f)
                canvas.drawRoundRect(sneaker, 30f, 30f, fillPaint)
                canvas.drawRoundRect(sneaker, 30f, 30f, strokePaint)
                // Sole
                val sole = RectF(90f, 300f, 390f, 350f)
                val whitePaint = Paint().apply {
                    color = Color.WHITE
                    isAntiAlias = true
                }
                canvas.drawRoundRect(sole, 15f, 15f, whitePaint)
                canvas.drawRoundRect(sole, 15f, 15f, strokePaint)
            }
            "coat" -> {
                path.moveTo(190f, 80f)
                path.lineTo(240f, 130f)
                path.lineTo(290f, 80f)
                path.lineTo(390f, 140f)
                path.lineTo(330f, 410f)
                path.lineTo(150f, 410f)
                path.lineTo(90f, 140f)
                path.close()
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
                // Overlap lapel
                canvas.drawLine(240f, 130f, 280f, 270f, strokePaint)
            }
            "watch" -> {
                // Watch strap
                canvas.drawRect(210f, 80f, 270f, 400f, fillPaint)
                canvas.drawRect(210f, 80f, 270f, 400f, strokePaint)
                // Circular dial
                val dialPaint = Paint().apply {
                    color = Color.WHITE
                    isAntiAlias = true
                }
                canvas.drawCircle(240f, 240f, 75f, dialPaint)
                canvas.drawCircle(240f, 240f, 75f, strokePaint)
                // Hands
                canvas.drawLine(240f, 240f, 240f, 190f, strokePaint)
                canvas.drawLine(240f, 240f, 275f, 240f, strokePaint)
            }
        }

        return bitmap
    }
}
