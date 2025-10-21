package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.ai.WardrobeIntelligenceEngine
import com.example.model.ClothingItem
import com.example.model.ManualEvaluationResult
import com.example.model.Outfit
import com.example.model.PackingPlan
import com.example.model.WeatherInfo
import com.example.ui.components.OutfitHeroCard
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOutfitScreen(
    wardrobe: List<ClothingItem>,
    weather: WeatherInfo,
    isGenerating: Boolean,
    currentResult: Outfit?,
    manualEvaluation: ManualEvaluationResult?,
    activePackingPlan: PackingPlan?,
    onGenerate: (occasion: String, style: String, forcedItemIds: List<String>, instruction: String?) -> Unit,
    onEvaluateManual: (selectedItemIds: List<String>, occasion: String, style: String) -> Unit,
    onWearOutfit: (Outfit) -> Unit,
    onSaveOutfit: (Outfit) -> Unit,
    onReserveEvent: (Outfit, String) -> Unit,
    onGenerateTravelPlan: (destination: String, days: Int, activities: List<String>) -> Unit,
    onClearTravelPlan: () -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: AI Stylist, 1: Manual Builder, 2: Travel & Capsule

    // Generator parameters
    var selectedOccasion by remember { mutableStateOf("University") }
    var selectedStyle by remember { mutableStateOf("Smart Casual") }
    var forcedItemId by remember { mutableStateOf<String?>(null) }
    var customInstruction by remember { mutableStateOf("") }

    // Event reservation
    var showReserveDialog by remember { mutableStateOf(false) }
    var eventNameInput by remember { mutableStateOf("Weekend Wedding") }

    // Manual Builder selections
    var selectedTopId by remember { mutableStateOf<String?>(null) }
    var selectedBottomId by remember { mutableStateOf<String?>(null) }
    var selectedShoeId by remember { mutableStateOf<String?>(null) }
    var selectedOuterwearId by remember { mutableStateOf<String?>(null) }

    // Travel planner inputs
    var destinationInput by remember { mutableStateOf("Paris") }
    var daysInput by remember { mutableStateOf("5") }

    val occasions = listOf("University", "Office", "Interview", "Date", "Casual", "Dinner", "Party", "Travel", "Gym", "Wedding")
    val styles = listOf("Smart Casual", "Casual", "Minimal", "Formal", "Streetwear", "Classic", "Sporty", "Elegant")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("create_outfit_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Tab Selector
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .testTag("create_mode_tabs")
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("AI Stylist", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Builder", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Travel & Capsule", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Luggage, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        // Active Result Hero Banner if present
        if (currentResult != null) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "YOUR STYLED OUTFIT",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = onClearResult) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val matchingItems = wardrobe.filter { it.id in currentResult.itemIds }
                    OutfitHeroCard(
                        outfit = currentResult,
                        items = if (matchingItems.isNotEmpty()) matchingItems else wardrobe.take(3),
                        onWearToday = { onWearOutfit(currentResult) },
                        onSave = { onSaveOutfit(currentResult) },
                        onRegenerate = {
                            onGenerate(
                                selectedOccasion,
                                selectedStyle,
                                if (forcedItemId != null) listOf(forcedItemId!!) else emptyList(),
                                customInstruction.ifBlank { null }
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OutlinedButton(
                            onClick = { showReserveDialog = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reserve for Event")
                        }
                    }

                    // Regeneration Quick Tweaks Chips
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Regeneration Variations:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tweaks = listOf("More Casual", "More Formal", "Different Shoes", "Avoid Dark Colors", "Comfort First", "Try Something Different")
                        items(tweaks) { tweak ->
                            SuggestionChip(
                                onClick = {
                                    onGenerate(
                                        selectedOccasion,
                                        selectedStyle,
                                        if (forcedItemId != null) listOf(forcedItemId!!) else emptyList(),
                                        tweak
                                    )
                                },
                                label = { Text(tweak) }
                            )
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            // === TAB 0: AI GENERATOR ===
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // 1. Select Occasion
                    Column {
                        Text(
                            text = "Occasion",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(occasions) { occ ->
                                FilterChip(
                                    selected = occ == selectedOccasion,
                                    onClick = { selectedOccasion = occ },
                                    label = { Text(occ) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }

                    // 2. Select Style
                    Column {
                        Text(
                            text = "Desired Style",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(styles) { st ->
                                FilterChip(
                                    selected = st == selectedStyle,
                                    onClick = { selectedStyle = st },
                                    label = { Text(st) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }

                    // 3. Current Weather Preview
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Weather Context: ${weather.temperatureCelsius}°C • ${weather.condition}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Stylist automatically balances fabrics for current weather.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 4. Force Item option ("Style This Item / Use This Item")
                    Column {
                        Text(
                            text = "Feature a Specific Item (Optional)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(wardrobe) { itm ->
                                val isSelected = itm.id == forcedItemId
                                Card(
                                    onClick = {
                                        forcedItemId = if (isSelected) null else itm.id
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.width(100.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            if (itm.imagePath.isNotBlank() && File(itm.imagePath).exists()) {
                                                Image(
                                                    painter = rememberAsyncImagePainter(File(itm.imagePath)),
                                                    contentDescription = itm.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = itm.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Custom prompt tweak input
                    OutlinedTextField(
                        value = customInstruction,
                        onValueChange = { customInstruction = it },
                        label = { Text("Natural Language Stylist (e.g. 'pack for a chilly evening')") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Generate Button
                    Button(
                        onClick = {
                            onGenerate(
                                selectedOccasion,
                                selectedStyle,
                                if (forcedItemId != null) listOf(forcedItemId!!) else emptyList(),
                                customInstruction.ifBlank { null }
                            )
                        },
                        enabled = !isGenerating && wardrobe.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("btn_trigger_generate"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Stylist composing outfit...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Outfit", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    // Surprise Me Button
                    OutlinedButton(
                        onClick = {
                            val randomOccasion = occasions.random()
                            val randomStyle = styles.random()
                            selectedOccasion = randomOccasion
                            selectedStyle = randomStyle
                            onGenerate(randomOccasion, randomStyle, emptyList(), null)
                        },
                        enabled = !isGenerating && wardrobe.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_surprise_me"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Surprise Me (Daily Discovery)")
                    }
                }
            }
        } else if (selectedTab == 1) {
            // === TAB 1: MANUAL BUILDER WITH "FIX MY OUTFIT" & SUBSTITUTIONS ===
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "Build & Evaluate Outfit",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    // Manual Slots
                    ManualItemSlot(
                        slotName = "Top",
                        items = wardrobe.filter { it.category in listOf("Tops", "Formalwear", "Sportswear") },
                        selectedId = selectedTopId,
                        onSelect = { selectedTopId = it }
                    )

                    ManualItemSlot(
                        slotName = "Bottom",
                        items = wardrobe.filter { it.category == "Bottoms" },
                        selectedId = selectedBottomId,
                        onSelect = { selectedBottomId = it }
                    )

                    ManualItemSlot(
                        slotName = "Shoes",
                        items = wardrobe.filter { it.category == "Shoes" },
                        selectedId = selectedShoeId,
                        onSelect = { selectedShoeId = it }
                    )

                    ManualItemSlot(
                        slotName = "Outerwear (Optional)",
                        items = wardrobe.filter { it.category == "Outerwear" },
                        selectedId = selectedOuterwearId,
                        onSelect = { selectedOuterwearId = it }
                    )

                    // Evaluate Outfit Button
                    val selectedIds = listOfNotNull(selectedTopId, selectedBottomId, selectedShoeId, selectedOuterwearId)
                    Button(
                        onClick = {
                            onEvaluateManual(selectedIds, selectedOccasion, selectedStyle)
                        },
                        enabled = selectedIds.size >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_evaluate_outfit"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Checklist, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Evaluate Outfit with AI")
                    }

                    // Display Manual Evaluation Result + "FIX MY OUTFIT"
                    manualEvaluation?.let { eval ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "AI Compatibility Evaluation",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${eval.overallScore}%",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Color Match", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(eval.colorMatch, fontWeight = FontWeight.SemiBold)
                                    }
                                    Column {
                                        Text("Occasion", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(eval.occasionMatch, fontWeight = FontWeight.SemiBold)
                                    }
                                    Column {
                                        Text("Weather", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(eval.weatherMatch, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = eval.feedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // FIX MY OUTFIT Recommendation
                                eval.suggestedFix?.let { fix ->
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Fix My Outfit: $fix", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val outfit = Outfit(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = "Custom $selectedStyle Outfit",
                                                itemIds = selectedIds,
                                                style = selectedStyle,
                                                occasion = selectedOccasion,
                                                weather = "${weather.temperatureCelsius}°C",
                                                explanation = eval.feedback,
                                                confidence = eval.overallScore
                                            )
                                            onWearOutfit(outfit)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Wear This")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val outfit = Outfit(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = "Custom $selectedStyle Outfit",
                                                itemIds = selectedIds,
                                                style = selectedStyle,
                                                occasion = selectedOccasion,
                                                weather = "${weather.temperatureCelsius}°C",
                                                explanation = eval.feedback,
                                                confidence = eval.overallScore
                                            )
                                            onSaveOutfit(outfit)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Save Outfit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // === TAB 2: TRAVEL MODE & CAPSULE WARDROBE ===
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "Travel Mode & Capsule Optimizer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Pack minimal pieces that maximize complete daily outfit combinations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = destinationInput,
                            onValueChange = { destinationInput = it },
                            label = { Text("Trip Destination") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = daysInput,
                            onValueChange = { daysInput = it },
                            label = { Text("Days Count") },
                            modifier = Modifier.weight(0.5f),
                            singleLine = true
                        )
                    }

                    Button(
                        onClick = {
                            val days = daysInput.toIntOrNull() ?: 4
                            onGenerateTravelPlan(destinationInput, days, listOf("Sightseeing", "Dinner", "Casual"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Luggage, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Packing Capsule")
                    }

                    // Display Packing Plan
                    activePackingPlan?.let { plan ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${plan.destination} (${plan.daysCount} Days)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    TextButton(onClick = onClearTravelPlan) {
                                        Text("Clear")
                                    }
                                }

                                Text(
                                    text = "Packed ${plan.packedItemIds.size} versatile items producing ${plan.generatedOutfits.size} unique looks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Items to pack in suitcase:", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(6.dp))

                                val packedItems = wardrobe.filter { it.id in plan.packedItemIds }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(packedItems) { itm ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = itm.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Daily Outfits Plan:", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(6.dp))

                                plan.generatedOutfits.forEach { outf ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(outf.name, style = MaterialTheme.typography.titleSmall)
                                            Button(
                                                onClick = { onWearOutfit(outf) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Wear", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 10-Item Capsule Wardrobe
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "10-Item Capsule Wardrobe",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "The most versatile core pieces in your closet to build a minimalist foundation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val capsule = remember(wardrobe) {
                                WardrobeIntelligenceEngine.generateCapsuleWardrobe(wardrobe, 10)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(capsule) { capItem ->
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.width(90.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                            ) {
                                                if (capItem.imagePath.isNotBlank() && File(capItem.imagePath).exists()) {
                                                    Image(
                                                        painter = rememberAsyncImagePainter(File(capItem.imagePath)),
                                                        contentDescription = capItem.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(capItem.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Reservation Dialog
    if (showReserveDialog && currentResult != null) {
        AlertDialog(
            onDismissRequest = { showReserveDialog = false },
            title = { Text("Reserve Outfit for Event") },
            text = {
                OutlinedTextField(
                    value = eventNameInput,
                    onValueChange = { eventNameInput = it },
                    label = { Text("Event Name (e.g. Wedding, Class Presentation)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReserveEvent(currentResult, eventNameInput)
                    showReserveDialog = false
                }) {
                    Text("Reserve")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReserveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ManualItemSlot(
    slotName: String,
    items: List<ClothingItem>,
    selectedId: String?,
    onSelect: (String?) -> Unit
) {
    Column {
        Text(
            text = slotName,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (items.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("No items in $slotName", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items) { itm ->
                    val isSelected = itm.id == selectedId
                    Card(
                        onClick = { onSelect(if (isSelected) null else itm.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.width(110.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (itm.imagePath.isNotBlank() && File(itm.imagePath).exists()) {
                                    Image(
                                        painter = rememberAsyncImagePainter(File(itm.imagePath)),
                                        contentDescription = itm.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = itm.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
