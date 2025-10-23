package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.*
import com.example.ui.theme.OutfitPlannerTheme
import com.example.viewmodel.AppDestination
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            OutfitPlannerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val wardrobe by viewModel.wardrobeItems.collectAsStateWithLifecycle()
                val outfits by viewModel.outfits.collectAsStateWithLifecycle()
                val history by viewModel.historyEntries.collectAsStateWithLifecycle()

                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.feedbackMessage) {
                    uiState.feedbackMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearFeedback()
                    }
                }

                if (uiState.isAppLockLocked) {
                    LockScreen(
                        onUnlock = { pin -> viewModel.unlockApp(pin) }
                    )
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar(
                                modifier = Modifier
                                    .testTag("bottom_nav_bar"),
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 6.dp
                            ) {
                                NavigationBarItem(
                                    selected = uiState.selectedDestination == AppDestination.HOME,
                                    onClick = { viewModel.setDestination(AppDestination.HOME) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.selectedDestination == AppDestination.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                            contentDescription = "Home"
                                        )
                                    },
                                    label = { Text("Home") },
                                    modifier = Modifier.testTag("nav_home")
                                )

                                NavigationBarItem(
                                    selected = uiState.selectedDestination == AppDestination.WARDROBE,
                                    onClick = { viewModel.setDestination(AppDestination.WARDROBE) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.selectedDestination == AppDestination.WARDROBE) Icons.Filled.Checkroom else Icons.Outlined.Checkroom,
                                            contentDescription = "Wardrobe"
                                        )
                                    },
                                    label = { Text("Wardrobe") },
                                    modifier = Modifier.testTag("nav_wardrobe")
                                )

                                NavigationBarItem(
                                    selected = uiState.selectedDestination == AppDestination.CREATE,
                                    onClick = { viewModel.setDestination(AppDestination.CREATE) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.selectedDestination == AppDestination.CREATE) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                            contentDescription = "Create"
                                        )
                                    },
                                    label = { Text("Create") },
                                    modifier = Modifier.testTag("nav_create")
                                )

                                NavigationBarItem(
                                    selected = uiState.selectedDestination == AppDestination.HISTORY,
                                    onClick = { viewModel.setDestination(AppDestination.HISTORY) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.selectedDestination == AppDestination.HISTORY) Icons.Filled.History else Icons.Outlined.History,
                                            contentDescription = "History"
                                        )
                                    },
                                    label = { Text("History") },
                                    modifier = Modifier.testTag("nav_history")
                                )

                                NavigationBarItem(
                                    selected = uiState.selectedDestination == AppDestination.ME,
                                    onClick = { viewModel.setDestination(AppDestination.ME) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.selectedDestination == AppDestination.ME) Icons.Filled.Person else Icons.Outlined.Person,
                                            contentDescription = "Me"
                                        )
                                    },
                                    label = { Text("Me") },
                                    modifier = Modifier.testTag("nav_me")
                                )
                            }
                        },
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (uiState.selectedDestination) {
                                AppDestination.HOME -> {
                                    val topPick = outfits.firstOrNull()
                                    HomeScreen(
                                        userName = uiState.userSession.displayName,
                                        weather = uiState.weather,
                                        todayPickOutfit = topPick,
                                        wardrobe = wardrobe,
                                        recentOutfits = outfits,
                                        onGenerateToday = {
                                            viewModel.generateTodayOutfit(
                                                occasion = "University",
                                                style = "Smart Casual"
                                            )
                                            viewModel.setDestination(AppDestination.CREATE)
                                        },
                                        onNavigateTo = { dest -> viewModel.setDestination(dest) },
                                        onWearOutfit = { outfit -> viewModel.wearOutfit(outfit) },
                                        onSaveOutfit = { outfit -> viewModel.saveOutfit(outfit) },
                                        onOutfitClick = { outfit ->
                                            viewModel.setDestination(AppDestination.CREATE)
                                        }
                                    )
                                }

                                AppDestination.WARDROBE -> {
                                    WardrobeScreen(
                                        items = wardrobe,
                                        onToggleFavorite = { id, cur -> viewModel.toggleItemFavorite(id, cur) },
                                        onUpdateLaundryStatus = { id, status -> viewModel.updateLaundryStatus(id, status) },
                                        onDeleteItem = { id -> viewModel.deleteItem(id) },
                                        onSaveNewItem = { name, cat, subcat, colors, pattern, mat, style, formality, seasons, occs, path, price ->
                                            viewModel.saveClothingItem(name, cat, subcat, colors, pattern, mat, style, formality, seasons, occs, path, price)
                                        },
                                        onAnalyzeImage = { uri, cat ->
                                            viewModel.analyzeNewClothing(uri, cat)
                                        },
                                        onStyleItem = { item ->
                                            viewModel.generateTodayOutfit(
                                                occasion = "University",
                                                style = item.style,
                                                forcedItemIds = listOf(item.id)
                                            )
                                            viewModel.setDestination(AppDestination.CREATE)
                                        }
                                    )
                                }

                                AppDestination.CREATE -> {
                                    CreateOutfitScreen(
                                        wardrobe = wardrobe,
                                        weather = uiState.weather,
                                        isGenerating = uiState.isGeneratingOutfit,
                                        currentResult = uiState.currentOutfitResult,
                                        manualEvaluation = uiState.manualEvaluation,
                                        activePackingPlan = uiState.activePackingPlan,
                                        onGenerate = { occasion, style, forced, instruction ->
                                            viewModel.generateTodayOutfit(occasion, style, forced, instruction)
                                        },
                                        onEvaluateManual = { ids, occasion, style ->
                                            viewModel.evaluateManualOutfit(ids, occasion, style)
                                        },
                                        onWearOutfit = { outfit -> viewModel.wearOutfit(outfit) },
                                        onSaveOutfit = { outfit -> viewModel.saveOutfit(outfit) },
                                        onReserveEvent = { outfit, eventName ->
                                            viewModel.reserveOutfitForEvent(outfit, eventName)
                                        },
                                        onGenerateTravelPlan = { destination, days, activities ->
                                            viewModel.createTravelPlan(destination, days, activities)
                                        },
                                        onClearTravelPlan = { viewModel.clearTravelPlan() },
                                        onClearResult = { viewModel.clearCurrentOutfitResult() }
                                    )
                                }

                                AppDestination.HISTORY -> {
                                    HistoryScreen(
                                        history = history,
                                        wardrobe = wardrobe,
                                        onUpdateRating = { id, rating, notes ->
                                            viewModel.updateHistoryRating(id, rating, notes)
                                        }
                                    )
                                }

                                AppDestination.ME -> {
                                    MeScreen(
                                        userSession = uiState.userSession,
                                        wardrobe = wardrobe,
                                        isAppLockEnabled = uiState.isAppLockEnabled,
                                        savedPin = uiState.savedPin,
                                        styleProfile = uiState.styleProfile,
                                        currentCity = uiState.weather.city,
                                        onToggleAppLock = { enabled, pin ->
                                            viewModel.toggleAppLock(enabled, pin)
                                        },
                                        onUpdateCity = { city ->
                                            viewModel.setCity(city)
                                        },
                                        onUpdateProfile = { profile ->
                                            viewModel.updateStyleProfile(profile)
                                        },
                                        onDeleteAllData = {
                                            viewModel.deleteAllUserData()
                                        },
                                        onPushGoogleDrive = { passphrase, token, onResult ->
                                            viewModel.pushToGoogleDrive(passphrase, token, onResult)
                                        },
                                        onRestoreGoogleDrive = { passphrase, token, onResult ->
                                            viewModel.restoreFromGoogleDrive(passphrase, token, onResult)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
