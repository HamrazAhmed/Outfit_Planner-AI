package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.window.Dialog
import coil.compose.rememberAsyncImagePainter
import com.example.ai.DetectedMetadata
import com.example.ai.WardrobeIntelligenceEngine
import com.example.model.ClothingItem
import com.example.model.Outfit
import com.example.ui.components.ClothingCard
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(
    items: List<ClothingItem>,
    onToggleFavorite: (String, Boolean) -> Unit,
    onUpdateLaundryStatus: (String, String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSaveNewItem: (
        name: String,
        category: String,
        subcategory: String,
        colors: List<String>,
        pattern: String,
        material: String,
        style: String,
        formality: String,
        seasons: List<String>,
        occasions: List<String>,
        imagePath: String,
        purchasePrice: Double
    ) -> Unit,
    onAnalyzeImage: suspend (Uri, String?) -> Pair<String, DetectedMetadata>,
    onStyleItem: (ClothingItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedItemForDetail by remember { mutableStateOf<ClothingItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Tops", "Bottoms", "Shoes", "Outerwear", "Accessories", "Formalwear", "Sportswear")

    val filteredItems = items.filter { item ->
        val matchesCategory = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
        val matchesSearch = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                item.colors.any { it.contains(searchQuery, ignoreCase = true) } ||
                item.style.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Item") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("fab_add_clothing")
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("wardrobe_screen")
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "My Wardrobe",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${items.size} curated items in your digital closet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("search_clothing_input"),
                placeholder = { Text("Search clothes, colors, occasions...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search"
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { cat ->
                    val isSelected = cat == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clothing Grid or Empty State
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Checkroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(18.dp)
                                    .size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No clothing matching \"$searchQuery\"" else "Your wardrobe is empty",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add your first clothing piece to start getting intelligent recommendations.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add First Item")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 80.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        ClothingCard(
                            item = item,
                            onClick = { selectedItemForDetail = item },
                            onFavoriteToggle = { onToggleFavorite(item.id, item.favorite) }
                        )
                    }
                }
            }
        }
    }

    // Detail Dialog
    selectedItemForDetail?.let { item ->
        ClothingDetailDialog(
            item = item,
            wardrobe = items,
            onDismiss = { selectedItemForDetail = null },
            onFavoriteToggle = { onToggleFavorite(item.id, item.favorite) },
            onUpdateLaundryStatus = { status -> onUpdateLaundryStatus(item.id, status) },
            onDelete = {
                onDeleteItem(item.id)
                selectedItemForDetail = null
            },
            onStyleThisItem = {
                onStyleItem(item)
                selectedItemForDetail = null
            }
        )
    }

    // Add Item Dialog
    if (showAddDialog) {
        AddClothingDialog(
            onDismiss = { showAddDialog = false },
            existingItems = items,
            onAnalyzeImage = onAnalyzeImage,
            onSave = { name, cat, subcat, colors, pattern, mat, style, formality, seasons, occasions, path, price ->
                onSaveNewItem(name, cat, subcat, colors, pattern, mat, style, formality, seasons, occasions, path, price)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun ClothingDetailDialog(
    item: ClothingItem,
    wardrobe: List<ClothingItem>,
    onDismiss: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onUpdateLaundryStatus: (String) -> Unit,
    onDelete: () -> Unit,
    onStyleThisItem: () -> Unit
) {
    val compatibleItems = remember(item, wardrobe) {
        WardrobeIntelligenceEngine.findCompatibleItems(item, wardrobe)
    }
    val outfitsCount = remember(item, wardrobe) {
        WardrobeIntelligenceEngine.countOutfitsForItem(item, wardrobe)
    }
    val generatedLooks = remember(item, wardrobe) {
        WardrobeIntelligenceEngine.generateLooksForItem(item, wardrobe)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(vertical = 16.dp)
                .testTag("clothing_detail_dialog")
        ) {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (item.imagePath.isNotBlank() && File(item.imagePath).exists()) {
                            Image(
                                painter = rememberAsyncImagePainter(File(item.imagePath)),
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Checkroom,
                                contentDescription = item.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .align(Alignment.Center),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onFavoriteToggle) {
                                Icon(
                                    imageVector = if (item.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Fav",
                                    tint = if (item.favorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${item.category} • ${item.subcategory} • ${item.style}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Wardrobe Intelligence Pill Banner
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "$outfitsCount Outfits Possible",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${compatibleItems.size} compatible wardrobe pieces",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Laundry / Availability Status Selector
                        Text("Availability & Laundry Status:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val statuses = listOf("Available", "In Laundry", "Dry Cleaning", "Stored")
                            items(statuses) { st ->
                                FilterChip(
                                    selected = item.laundryStatus == st,
                                    onClick = { onUpdateLaundryStatus(st) },
                                    label = { Text(st) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AttributeBadge("Colors", item.colors.joinToString(", "))
                            AttributeBadge("Material", item.material)
                            AttributeBadge("Worn", "${item.wearCount} times")
                        }

                        if (item.purchasePrice > 0) {
                            val cpw = if (item.wearCount > 0) String.format("%.2f", item.purchasePrice / item.wearCount) else String.format("%.2f", item.purchasePrice)
                            Spacer(modifier = Modifier.height(8.dp))
                            AttributeBadge("Cost Per Wear", "$$cpw ($${item.purchasePrice.toInt()} retail)")
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Best Matches Preview
                        if (compatibleItems.isNotEmpty()) {
                            Text(
                                text = "BEST COMPATIBLE PIECES",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(compatibleItems.take(6)) { comp ->
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        modifier = Modifier.width(90.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.background)
                                            ) {
                                                if (comp.imagePath.isNotBlank() && File(comp.imagePath).exists()) {
                                                    Image(
                                                        painter = rememberAsyncImagePainter(File(comp.imagePath)),
                                                        contentDescription = comp.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(comp.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // More Ways To Wear This Item Preview
                        if (generatedLooks.isNotEmpty()) {
                            Text(
                                text = "MORE WAYS TO WEAR THIS",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                generatedLooks.forEach { look ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(look.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                                Text(look.occasion, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    "${look.confidence}% Match",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStyleThisItem,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Style This Item")
                            }

                            OutlinedButton(
                                onClick = onDelete,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttributeBadge(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddClothingDialog(
    onDismiss: () -> Unit,
    existingItems: List<ClothingItem>,
    onAnalyzeImage: suspend (Uri, String?) -> Pair<String, DetectedMetadata>,
    onSave: (
        name: String,
        category: String,
        subcategory: String,
        colors: List<String>,
        pattern: String,
        material: String,
        style: String,
        formality: String,
        seasons: List<String>,
        occasions: List<String>,
        imagePath: String,
        purchasePrice: Double
    ) -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1: Choose photo, 2: Review AI details
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var savedImagePath by remember { mutableStateOf("") }
    var isAnalyzing by remember { mutableStateOf(false) }

    // Form fields
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tops") }
    var subcategory by remember { mutableStateOf("Shirt") }
    var colorText by remember { mutableStateOf("Navy, White") }
    var material by remember { mutableStateOf("Cotton") }
    var style by remember { mutableStateOf("Smart Casual") }
    var formality by remember { mutableStateOf("Medium") }
    var occasionText by remember { mutableStateOf("University, Casual, Office") }
    var priceText by remember { mutableStateOf("") }

    // Similar / Duplicate Item Detection Warning
    var similarItemNotice by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            isAnalyzing = true
            coroutineScope.launch {
                val (path, metadata) = onAnalyzeImage(uri, category)
                savedImagePath = path
                name = metadata.nameSuggestion
                category = metadata.category
                subcategory = metadata.subcategory
                colorText = metadata.colors.joinToString(", ")
                material = metadata.material
                style = metadata.style
                formality = metadata.formality
                occasionText = metadata.occasions.joinToString(", ")

                // Check for similar items in wardrobe
                val similar = existingItems.filter { it.category == metadata.category && it.subcategory == metadata.subcategory }
                if (similar.isNotEmpty()) {
                    similarItemNotice = "You already own ${similar.size} similar ${metadata.subcategory} item(s) in your wardrobe."
                }

                isAnalyzing = false
                step = 2
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("add_clothing_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (step == 1) "Add Clothing Item" else "Review AI Analysis",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isAnalyzing) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Analyzing your clothing with AI...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Extracting category, colors, material, and occasions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (step == 1) {
                    // Pick photo options
                    Text(
                        text = "Choose an image of your garment to automatically detect metadata.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(
                        onClick = {
                            photoPickerLauncher.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .testTag("btn_select_gallery_photo")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Select from Photos / Camera", fontWeight = FontWeight.SemiBold)
                            Text("Fast, private & zero-permission", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Or enter manually
                    TextButton(
                        onClick = { step = 2 },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Or Enter Details Manually")
                    }
                } else {
                    // Step 2: Review and edit detected metadata
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        similarItemNotice?.let { notice ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Item Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = { category = it },
                                label = { Text("Category") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = subcategory,
                                onValueChange = { subcategory = it },
                                label = { Text("Subcategory") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = colorText,
                                onValueChange = { colorText = it },
                                label = { Text("Colors") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = style,
                                onValueChange = { style = it },
                                label = { Text("Style") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = occasionText,
                                onValueChange = { occasionText = it },
                                label = { Text("Occasions") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it },
                                label = { Text("Price ($)") },
                                modifier = Modifier.weight(0.6f),
                                singleLine = true
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                val colorsList = colorText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val occList = occasionText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val price = priceText.toDoubleOrNull() ?: 0.0
                                onSave(
                                    name.ifBlank { "$subcategory in $category" },
                                    category,
                                    subcategory,
                                    colorsList,
                                    "Solid",
                                    material,
                                    style,
                                    formality,
                                    listOf("All Season"),
                                    occList,
                                    savedImagePath,
                                    price
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_confirm_add_item"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save to Wardrobe")
                        }
                    }
                }
            }
        }
    }
}
