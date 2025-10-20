package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DetectedMetadata
import com.example.ai.GeminiAIService
import com.example.ai.WardrobeIntelligenceEngine
import com.example.data.backup.WardrobeBackupManager
import com.example.data.local.AppDatabase
import com.example.data.repository.WardrobeRepository
import com.example.model.*
import com.example.util.ImageStorageHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppDestination {
    HOME,
    WARDROBE,
    CREATE,
    HISTORY,
    ME
}

data class AppUiState(
    val selectedDestination: AppDestination = AppDestination.HOME,
    val isAppLockLocked: Boolean = false,
    val userSession: UserSession = UserSession(),
    val isAppLockEnabled: Boolean = false,
    val savedPin: String = "1234",
    val weather: WeatherInfo = WeatherInfo(),
    val styleProfile: StyleProfile = StyleProfile(),
    val isGeneratingOutfit: Boolean = false,
    val isAnalyzingClothing: Boolean = false,
    val currentOutfitResult: Outfit? = null,
    val feedbackMessage: String? = null,
    val manualEvaluation: ManualEvaluationResult? = null,
    val activePackingPlan: PackingPlan? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = WardrobeRepository(application, db.wardrobeDao())
    private val aiService = GeminiAIService()

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val wardrobeItems: StateFlow<List<ClothingItem>> = repository.clothingItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outfits: StateFlow<List<Outfit>> = repository.outfits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyEntries: StateFlow<List<OutfitHistory>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.initializeIfEmpty()
        }

        viewModelScope.launch {
            repository.isAppLockEnabled.collect { enabled ->
                _uiState.update { it.copy(isAppLockEnabled = enabled, isAppLockLocked = enabled) }
            }
        }

        viewModelScope.launch {
            repository.savedPinCode.collect { pin ->
                _uiState.update { it.copy(savedPin = pin) }
            }
        }

        viewModelScope.launch {
            repository.userSession.collect { session ->
                _uiState.update { it.copy(userSession = session) }
            }
        }

        viewModelScope.launch {
            repository.userCity.collect { city ->
                _uiState.update { it.copy(weather = it.weather.copy(city = city)) }
            }
        }
    }

    fun setDestination(dest: AppDestination) {
        _uiState.update { it.copy(selectedDestination = dest) }
    }

    fun unlockApp(pin: String): Boolean {
        if (pin == _uiState.value.savedPin) {
            _uiState.update { it.copy(isAppLockLocked = false) }
            return true
        }
        return false
    }

    fun toggleAppLock(enabled: Boolean, pin: String = "1234") {
        viewModelScope.launch {
            repository.setAppLock(enabled, pin)
        }
    }

    fun setCity(city: String) {
        viewModelScope.launch {
            repository.setCity(city)
        }
    }

    fun toggleItemFavorite(itemId: String, current: Boolean) {
        viewModelScope.launch {
            repository.toggleItemFavorite(itemId, !current)
        }
    }

    fun updateLaundryStatus(itemId: String, status: String) {
        viewModelScope.launch {
            repository.updateLaundryStatus(itemId, status)
            showFeedback("Status set to $status")
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteClothingItem(itemId)
            showFeedback("Item removed from wardrobe")
        }
    }

    fun toggleOutfitFavorite(outfitId: String, current: Boolean) {
        viewModelScope.launch {
            repository.toggleOutfitFavorite(outfitId, !current)
        }
    }

    fun wearOutfit(outfit: Outfit) {
        viewModelScope.launch {
            repository.markOutfitWorn(outfit)
            showFeedback("Outfit logged as worn today! Wear count updated.")
        }
    }

    fun saveOutfit(outfit: Outfit) {
        viewModelScope.launch {
            repository.saveOutfit(outfit)
            showFeedback("Outfit saved to your collection")
        }
    }

    fun reserveOutfitForEvent(outfit: Outfit, eventName: String) {
        viewModelScope.launch {
            repository.saveOutfit(outfit.copy(reservedEventName = eventName))
            showFeedback("Outfit reserved for $eventName")
        }
    }

    fun updateHistoryRating(historyId: String, rating: String, notes: String) {
        viewModelScope.launch {
            repository.updateHistoryFeedback(historyId, rating, notes)
            showFeedback("Feedback updated")
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun showFeedback(msg: String) {
        _uiState.update { it.copy(feedbackMessage = msg) }
    }

    fun generateTodayOutfit(
        occasion: String = "Casual",
        style: String = "Smart Casual",
        forcedItemIds: List<String> = emptyList(),
        instruction: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingOutfit = true) }
            val currentWardrobe = wardrobeItems.value.filter { it.laundryStatus == "Available" }
            val result = aiService.recommendOutfit(
                wardrobe = if (currentWardrobe.isNotEmpty()) currentWardrobe else wardrobeItems.value,
                occasion = occasion,
                style = style,
                weather = _uiState.value.weather,
                profile = _uiState.value.styleProfile,
                forcedItemIds = forcedItemIds,
                instruction = instruction
            )
            _uiState.update {
                it.copy(
                    isGeneratingOutfit = false,
                    currentOutfitResult = result
                )
            }
        }
    }

    fun clearCurrentOutfitResult() {
        _uiState.update { it.copy(currentOutfitResult = null) }
    }

    fun evaluateManualOutfit(selectedItemIds: List<String>, occasion: String, style: String) {
        viewModelScope.launch {
            val items = wardrobeItems.value.filter { it.id in selectedItemIds }
            val eval = aiService.evaluateManualOutfit(
                items = items,
                occasion = occasion,
                style = style,
                weather = _uiState.value.weather
            )
            _uiState.update { it.copy(manualEvaluation = eval) }
        }
    }

    fun createTravelPlan(destination: String, days: Int, activities: List<String>) {
        val plan = WardrobeIntelligenceEngine.generatePackingPlan(
            destination = destination,
            daysCount = days,
            activities = activities,
            wardrobe = wardrobeItems.value
        )
        _uiState.update { it.copy(activePackingPlan = plan) }
        showFeedback("Travel capsule generated for $destination ($days days)")
    }

    fun clearTravelPlan() {
        _uiState.update { it.copy(activePackingPlan = null) }
    }

    suspend fun analyzeNewClothing(uri: Uri, fallbackCategory: String?): Pair<String, DetectedMetadata> {
        _uiState.update { it.copy(isAnalyzingClothing = true) }
        val filePath = ImageStorageHelper.saveImageFromUri(getApplication(), uri)
        val imageBytes = ImageStorageHelper.getBytesFromPath(filePath)
        val detected = aiService.analyzeImage(imageBytes, fallbackCategory)
        _uiState.update { it.copy(isAnalyzingClothing = false) }
        return filePath to detected
    }

    fun saveClothingItem(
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
        purchasePrice: Double = 0.0
    ) {
        viewModelScope.launch {
            val item = ClothingItem(
                id = UUID.randomUUID().toString(),
                name = name,
                category = category,
                subcategory = subcategory,
                colors = colors,
                pattern = pattern,
                material = material,
                style = style,
                formality = formality,
                seasons = seasons,
                occasions = occasions,
                imagePath = imagePath,
                purchasePrice = purchasePrice
            )
            repository.addClothingItem(item)

            // Calculate purchase impact: how many outfits unlocked
            val unlocked = WardrobeIntelligenceEngine.countOutfitsForItem(item, wardrobeItems.value)
            showFeedback("Added to wardrobe! Unlocks ~$unlocked new outfit combinations.")
        }
    }

    fun updateStyleProfile(profile: StyleProfile) {
        _uiState.update { it.copy(styleProfile = profile) }
        showFeedback("Style profile updated")
    }

    fun pushToGoogleDrive(passphrase: String, accessToken: String?, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val res = WardrobeBackupManager.pushToGoogleDrive(getApplication(), db.wardrobeDao(), passphrase, accessToken)
            onResult(res)
        }
    }

    fun restoreFromGoogleDrive(passphrase: String, accessToken: String?, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val res = WardrobeBackupManager.restoreFromGoogleDrive(getApplication(), db.wardrobeDao(), passphrase, accessToken)
            onResult(res)
        }
    }

    fun deleteAllUserData() {
        viewModelScope.launch {
            repository.clearAllData()
            showFeedback("All wardrobe data has been reset.")
        }
    }
}
