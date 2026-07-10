package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.PlantAnalysis
import com.example.data.repository.PlantiaRepository
import com.example.ui.navigation.Screen
import com.example.ui.util.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlantiaViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = PlantiaRepository(application)
    private val prefs = PreferencesManager(application)

    // Local lists fed directly from database reactive flows
    val historyList: StateFlow<List<PlantAnalysis>> = repository.getAllAnalyses()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteList: StateFlow<List<PlantAnalysis>> = repository.getFavoriteAnalyses()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI state flags
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _lastAnalysis = MutableStateFlow<PlantAnalysis?>(null)
    val lastAnalysis: StateFlow<PlantAnalysis?> = _lastAnalysis.asStateFlow()

    private val _isPremium = MutableStateFlow(prefs.isPremium)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(prefs.isDarkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun toggleTheme() {
        val nextTheme = !_isDarkTheme.value
        prefs.isDarkTheme = nextTheme
        _isDarkTheme.value = nextTheme
    }

    // Chatbot messaging threads
    private val _chatMessages = MutableStateFlow<List<Pair<String, String>>>(
        listOf(
            "model" to "Bonjour ! Je suis Plantia, votre assistante botanique par IA. Posez-moi vos questions sur l'entretien, l'arrosage ou la santé de vos plantes !"
        )
    )
    val chatMessages: StateFlow<List<Pair<String, String>>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // State flow for selected plant diagnostics detail page
    private val _selectedAnalysis = MutableStateFlow<PlantAnalysis?>(null)
    val selectedAnalysis: StateFlow<PlantAnalysis?> = _selectedAnalysis.asStateFlow()

    fun completeOnboarding(onNavigate: () -> Unit) {
        prefs.isOnboardingCompleted = true
        onNavigate()
    }

    fun setPremium(premium: Boolean) {
        prefs.isPremium = premium
        _isPremium.value = premium
    }

    fun clearError() {
        _error.value = null
    }

    fun loadSelectedAnalysis(id: String) {
        viewModelScope.launch {
            val plant = repository.getAnalysisById(id)
            _selectedAnalysis.value = plant
        }
    }

    /**
     * Core Method: Runs base64 image encoding and triggers Gemini multimodal analysis.
     * Integrates saving results into the Local SQLite Room Database Cache.
     */
    fun analyzePlantImage(
        bitmap: Bitmap,
        organ: String = "leaf",
        presetName: String? = null,
        presetType: String? = null,
        onCompleted: (String) -> Unit
    ) {
        analyzePlantImages(listOf(bitmap), organ, presetName, presetType, onCompleted)
    }

    /**
     * Multiple Photo Core Method: Runs base64 image encoding of 1 to 4 images and triggers Gemini multimodal analysis.
     */
    fun analyzePlantImages(
        bitmaps: List<Bitmap>,
        organ: String = "leaf",
        presetName: String? = null,
        presetType: String? = null,
        onCompleted: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            var locationCtx: String? = null
            try {
                if (androidx.core.content.ContextCompat.checkSelfPermission(
                        getApplication(),
                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    val locationManager = getApplication<Application>().getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
                    val provider = android.location.LocationManager.NETWORK_PROVIDER
                    val location = locationManager?.getLastKnownLocation(provider)
                    if (location != null) {
                        locationCtx = "Latitude: ${location.latitude}, Longitude: ${location.longitude}"
                        Log.d("PlantiaViewModel", "GPS/Network Location found for toxicity radar: $locationCtx")
                    }
                }
            } catch (e: Exception) {
                Log.e("PlantiaViewModel", "Could not fetch GPS location", e)
            }
            
            val result = repository.analyzePlantImages(bitmaps, organ, presetName, presetType, locationCtx = locationCtx)
            _isLoading.value = false

            result.onSuccess { analysis ->
                _lastAnalysis.value = analysis
                _selectedAnalysis.value = analysis
                onCompleted(analysis.id)
            }.onFailure { exception ->
                Log.e("PlantiaViewModel", "API connection failed", exception)
                _error.value = exception.localizedMessage ?: "Une erreur réseau ou d'API est survenue durant la reconnaissance horticole multilimages."
            }
        }
    }

    /**
     * Manual Identification Option: Enriches care card and botanical details from Perenual / Trefle / Gemini via text-only query.
     */
    fun registerPlantManually(queryName: String, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val result = repository.manuallyIdentifyPlant(queryName)
            _isLoading.value = false

            result.onSuccess { analysis ->
                _lastAnalysis.value = analysis
                _selectedAnalysis.value = analysis
                onCompleted(analysis.id)
            }.onFailure { exception ->
                Log.e("PlantiaViewModel", "Manual plant registration failed", exception)
                _error.value = exception.localizedMessage ?: "Impossible de créer la fiche botanique. Veuillez vérifier vos clés API et votre saisie."
            }
        }
    }

    fun toggleFavorite(analysisId: String, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(analysisId, isFavorite)
            // Synchronize selected detail state
            _selectedAnalysis.value?.let { 
                if (it.id == analysisId) {
                    _selectedAnalysis.value = it.copy(isFavorite = isFavorite)
                }
            }
        }
    }

    fun deleteAnalysis(analysisId: String) {
        viewModelScope.launch {
            repository.deleteAnalysis(analysisId)
            if (_selectedAnalysis.value?.id == analysisId) {
                _selectedAnalysis.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    /**
     * Chatbot intelligence engine
     */
    fun sendChatMessage(message: String) {
        if (message.isBlank()) return
        
        // Add user statement immediately to bubble state
        val updatedHistory = _chatMessages.value.toMutableList()
        updatedHistory.add("user" to message)
        _chatMessages.value = updatedHistory
        
        _isChatLoading.value = true
        
        viewModelScope.launch {
            val result = repository.chatWithPlantia(updatedHistory, message)
            _isChatLoading.value = false

            result.onSuccess { response ->
                val newHistory = _chatMessages.value.toMutableList()
                newHistory.add("model" to response)
                _chatMessages.value = newHistory
            }.onFailure { exception ->
                val newHistory = _chatMessages.value.toMutableList()
                newHistory.add("model" to "Désolé, j'ai rencontré un problème : ${exception.localizedMessage}. Vérifiez votre connexion internet ou vos clés API.")
                _chatMessages.value = newHistory
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = listOf(
            "model" to "Fil de discussion réinitialisé. Comment puis-je vous aider aujourd'hui ?"
        )
    }

    fun clearLastAnalysisContext() {
        _lastAnalysis.value = null
    }

    // Resolves startup destination at splash screen launch
    fun checkStartDestination(): String {
        return if (!prefs.isOnboardingCompleted) {
            Screen.Onboarding.route
        } else {
            Screen.Home.route
        }
    }
}
