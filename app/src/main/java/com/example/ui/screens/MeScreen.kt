package com.example.ui.screens

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.WardrobeIntelligenceEngine
import com.example.model.ClothingItem
import com.example.model.StyleProfile
import com.example.model.UserSession

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeScreen(
    userSession: UserSession,
    wardrobe: List<ClothingItem>,
    isAppLockEnabled: Boolean,
    savedPin: String,
    styleProfile: StyleProfile,
    currentCity: String,
    onToggleAppLock: (Boolean, String) -> Unit,
    onUpdateCity: (String) -> Unit,
    onUpdateProfile: (StyleProfile) -> Unit,
    onDeleteAllData: () -> Unit,
    onPushGoogleDrive: ((passphrase: String, token: String?, onResult: (Result<String>) -> Unit) -> Unit)? = null,
    onRestoreGoogleDrive: ((passphrase: String, token: String?, onResult: (Result<Int>) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf(savedPin) }
    var showCityDialog by remember { mutableStateOf(false) }
    var cityInput by remember { mutableStateOf(currentCity) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showDriveDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Comprehensive Wardrobe Analytics
    val analytics = remember(wardrobe) {
        WardrobeIntelligenceEngine.calculateAnalytics(wardrobe)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("me_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. User Profile Header
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = userSession.displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userSession.displayName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = userSession.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Google Account Verified",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Wardrobe Health & Utilization Score
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WARDROBE HEALTH",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                "${analytics.utilizationPercentage}% Utilized",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItem(label = "Total Items", value = "${analytics.totalItems}")
                        StatItem(label = "Possible Outfits", value = "${analytics.totalPossibleOutfits}")
                        StatItem(label = "Times Worn", value = "${analytics.totalWornTimes}")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Most Worn: ${analytics.mostWornItem?.name ?: "None"} (${analytics.mostWornItem?.wearCount ?: 0}x)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Style DNA
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Your Style DNA",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Real-time aesthetic profile derived from your wardrobe and worn outfits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Aesthetic Breakdown:", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    analytics.styleDistribution.forEach { (styleName, count) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(styleName, style = MaterialTheme.typography.bodyMedium)
                            Text("$count items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Preferred Styles:", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    val allStyles = listOf("Smart Casual", "Minimal", "Casual", "Formal", "Streetwear", "Sporty", "Traditional")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allStyles) { st ->
                            val selected = styleProfile.preferredStyles.contains(st)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) {
                                        styleProfile.preferredStyles - st
                                    } else {
                                        styleProfile.preferredStyles + st
                                    }
                                    onUpdateProfile(styleProfile.copy(preferredStyles = updated))
                                },
                                label = { Text(st) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Preferred Colors:", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    val allColors = listOf("White", "Black", "Navy", "Beige", "Grey", "Olive", "Brown")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allColors) { col ->
                            val selected = styleProfile.preferredColors.contains(col)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) {
                                        styleProfile.preferredColors - col
                                    } else {
                                        styleProfile.preferredColors + col
                                    }
                                    onUpdateProfile(styleProfile.copy(preferredColors = updated))
                                },
                                label = { Text(col) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Privacy & Security / Settings
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Privacy & App Settings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // App Lock toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("App Privacy Lock", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (isAppLockEnabled) "PIN: •••• required on open" else "Disabled (Direct open)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isAppLockEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    showPinDialog = true
                                } else {
                                    onToggleAppLock(false, savedPin)
                                }
                            },
                            modifier = Modifier.testTag("switch_app_lock")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Weather City Setting
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Styling City / Location", fontWeight = FontWeight.SemiBold)
                            Text(currentCity, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showCityDialog = true }) {
                            Text("Change")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Cloud Backup & Offline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Offline & Private Storage", fontWeight = FontWeight.SemiBold)
                            Text("All photos stored privately on device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Google Drive Cloud Backup
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Google Drive Cloud Sync", fontWeight = FontWeight.SemiBold)
                            Text("AES-256 encrypted cloud backup & restore", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showDriveDialog = true }) {
                            Text("Sync")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Data Reset
                    TextButton(
                        onClick = { showDeleteConfirmDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("btn_delete_all_data")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete All Wardrobe Data")
                    }
                }
            }
        }
    }

    // PIN Setup Dialog
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit Privacy PIN") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4) pinInput = it },
                    label = { Text("4-digit PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onToggleAppLock(true, pinInput.ifBlank { "1234" })
                    showPinDialog = false
                }) {
                    Text("Save & Enable")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // City Change Dialog
    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Update City for Weather") },
            text = {
                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    label = { Text("City Name (e.g. London, Tokyo, New York)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateCity(cityInput.ifBlank { "San Francisco" })
                    showCityDialog = false
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Google Drive Dialog
    if (showDriveDialog) {
        var passphrase by remember { mutableStateOf("") }
        var tokenInput by remember { mutableStateOf("") }
        var isBusy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isBusy) showDriveDialog = false },
            title = { Text("Google Drive Cloud Sync", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Backup and restore your digital wardrobe using AES-256-GCM encryption linked directly to Google Drive (OutfitPlanner_Encrypted_Backup.pvault).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Passphrase (min 6 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Google OAuth Token (optional for local cache)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !isBusy && passphrase.length >= 6,
                        onClick = {
                            isBusy = true
                            val tok = tokenInput.trim().ifEmpty { null }
                            onPushGoogleDrive?.invoke(passphrase, tok) { res ->
                                isBusy = false
                                res.onSuccess {
                                    Toast.makeText(context, "Drive sync: $it", Toast.LENGTH_LONG).show()
                                    showDriveDialog = false
                                }.onFailure { e ->
                                    Toast.makeText(context, "Drive sync failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            } ?: run { isBusy = false }
                        }
                    ) {
                        Text("Push to Drive")
                    }
                    OutlinedButton(
                        enabled = !isBusy && passphrase.length >= 6,
                        onClick = {
                            isBusy = true
                            val tok = tokenInput.trim().ifEmpty { null }
                            onRestoreGoogleDrive?.invoke(passphrase, tok) { res ->
                                isBusy = false
                                res.onSuccess { count ->
                                    Toast.makeText(context, "Restored $count wardrobe items from Drive!", Toast.LENGTH_LONG).show()
                                    showDriveDialog = false
                                }.onFailure { e ->
                                    Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            } ?: run { isBusy = false }
                        }
                    ) {
                        Text("Restore")
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !isBusy, onClick = { showDriveDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Delete Confirmation
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete All Data?") },
            text = { Text("This will permanently remove all digital clothes, outfits, and history from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllData()
                        showDeleteConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
