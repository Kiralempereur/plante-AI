package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthResult
import com.example.data.auth.AuthState
import com.example.data.auth.FirebaseAuthManager
import com.example.data.auth.FirestoreUserRepository
import com.example.data.auth.isSignedIn
import com.example.data.model.PlantAnalysis
import com.example.data.model.UserProfile
import com.example.data.remote.AnalysisErrors
import com.example.data.repository.PlantiaRepository
import com.example.ui.navigation.Screen
import com.example.ui.util.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class PlantiaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlantiaRepository(application)
    private val prefs = PreferencesManager(application)
    private val authManager = FirebaseAuthManager(application)
    private val userRepo = FirestoreUserRepository(application)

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


    private val _isDarkTheme = MutableStateFlow(prefs.isDarkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _userName = MutableStateFlow(prefs.userName)
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _profilePhotoPath = MutableStateFlow(prefs.profilePhotoPath)
    val profilePhotoPath: StateFlow<String?> = _profilePhotoPath.asStateFlow()

    // -----------------------------------------------------------------
    // Authentication state (chantier 3, phase 1).
    // Optional login — the app always works in guest mode. authState reflects
    // the current Firebase user, or Guest when nobody is signed in / when
    // Firebase is not configured on this build.
    // -----------------------------------------------------------------
    val authState: StateFlow<AuthState> = authManager.authStateFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = if (authManager.isConfigured) AuthState.Loading else AuthState.Guest
        )

    val isFirebaseConfigured: Boolean get() = authManager.isConfigured

    /** One-shot auth-related error to show in the UI. Cleared by the caller. */
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    /** When true, an auth request is in flight (button spinner). */
    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            _isAuthLoading.value = true
            val result = authManager.signIn(email, password)
            if (result is AuthResult.Success) {
                val user = authManager.currentUser()
                if (user != null) {
                    // Suspended-account gate. If the user was banned by the admin, we
                    // sign them straight back out and surface a French error message.
                    val suspended = userRepo.isSuspended(user.uid)
                    if (suspended) {
                        authManager.signOut()
                        _isAuthLoading.value = false
                        _authError.value = "Ce compte a été suspendu. Contactez l'administrateur."
                        return@launch
                    }
                    // Self-heal: create the Firestore profile if a legacy account has none.
                    userRepo.ensureUserProfile(
                        uid = user.uid,
                        email = user.email ?: email,
                        displayName = user.displayName ?: email.substringBefore('@')
                    )
                }
            }
            _isAuthLoading.value = false
            when (result) {
                AuthResult.Success -> onSuccess()
                is AuthResult.Failure -> _authError.value = result.message
            }
        }
    }

    fun signUp(email: String, password: String, displayName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            _isAuthLoading.value = true
            val result = authManager.signUp(email, password, displayName)
            if (result is AuthResult.Success) {
                if (displayName.isNotBlank()) setUserName(displayName)
                val user = authManager.currentUser()
                if (user != null) {
                    userRepo.ensureUserProfile(
                        uid = user.uid,
                        email = user.email ?: email,
                        displayName = displayName.ifBlank { email.substringBefore('@') }
                    )
                }
            }
            _isAuthLoading.value = false
            when (result) {
                AuthResult.Success -> onSuccess()
                is AuthResult.Failure -> _authError.value = result.message
            }
        }
    }

    fun sendPasswordReset(email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            _isAuthLoading.value = true
            val result = authManager.sendPasswordReset(email)
            _isAuthLoading.value = false
            when (result) {
                AuthResult.Success -> onSuccess()
                is AuthResult.Failure -> _authError.value = result.message
            }
        }
    }

    fun signOut() {
        authManager.signOut()
    }

    fun clearAuthError() {
        _authError.value = null
    }

    // -----------------------------------------------------------------
    // Admin panel state (chantier 3, phase 2).
    // Callers MUST have already checked that authState is Authenticated with
    // isAdmin == true. Firestore rules do the same check server-side.
    // -----------------------------------------------------------------
    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _isAdminLoading = MutableStateFlow(false)
    val isAdminLoading: StateFlow<Boolean> = _isAdminLoading.asStateFlow()

    fun loadUsers() {
        val state = authState.value
        if (state !is AuthState.Authenticated || !state.isAdmin) {
            Log.w("PlantiaViewModel", "loadUsers ignored: caller is not admin")
            return
        }
        viewModelScope.launch {
            _isAdminLoading.value = true
            _adminUsers.value = userRepo.listAllUsers()
            _isAdminLoading.value = false
        }
    }

    fun toggleUserSuspension(uid: String, suspended: Boolean) {
        val state = authState.value
        if (state !is AuthState.Authenticated || !state.isAdmin) return
        viewModelScope.launch {
            val ok = userRepo.setSuspended(uid, suspended)
            if (ok) {
                _adminUsers.value = _adminUsers.value.map {
                    if (it.uid == uid) it.copy(suspended = suspended) else it
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Scanner working state (hoisted here so it survives tab switches and
    // configuration changes). The ScannerScreen composable is disposed every
    // time the user leaves the tab; keeping the captured images and the
    // selected organ in the ViewModel is what makes the scanner "persistent"
    // and never lose imported photos. Analysis is only ever triggered by an
    // explicit user action — nothing here auto-starts a scan.
    // ---------------------------------------------------------------------
    private val _scannerImages = MutableStateFlow<List<Bitmap>>(emptyList())
    val scannerImages: StateFlow<List<Bitmap>> = _scannerImages.asStateFlow()

    private val _scannerOrgan = MutableStateFlow("leaf")
    val scannerOrgan: StateFlow<String> = _scannerOrgan.asStateFlow()

    /** Max photos of the same plant that can be stacked for a multi-angle scan. */
    val maxScannerImages = 4

    /** Adds a captured/imported photo. Returns false if the 4-photo limit is reached. */
    fun addScannerImage(bitmap: Bitmap): Boolean {
        if (_scannerImages.value.size >= maxScannerImages) return false
        _scannerImages.value = _scannerImages.value + bitmap
        return true
    }

    fun removeScannerImage(index: Int) {
        _scannerImages.value = _scannerImages.value.filterIndexed { i, _ -> i != index }
    }

    fun clearScannerImages() {
        _scannerImages.value = emptyList()
    }

    fun setScannerOrgan(organ: String) {
        _scannerOrgan.value = organ
    }

    fun setUserName(name: String) {
        val clean = name.trim().ifBlank { "Cultivateur Plantia" }
        prefs.userName = clean
        _userName.value = clean
    }

    fun setProfilePhoto(path: String) {
        prefs.profilePhotoPath = path
        _profilePhotoPath.value = path
    }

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
                        // Rounded to ~11 km: a region is enough for climate context,
                        // and the user's exact position never leaves the device.
                        val lat = Math.round(location.latitude * 10) / 10.0
                        val lon = Math.round(location.longitude * 10) / 10.0
                        locationCtx = "Région approximative : latitude $lat, longitude $lon"
                        Log.d("PlantiaViewModel", "GPS/Network Location found for toxicity radar: $locationCtx")
                    }
                }
            } catch (e: Exception) {
                Log.e("PlantiaViewModel", "Could not fetch GPS location", e)
            }
            
            // Hard safety timeout so the loading screen can never hang forever,
            // even if every network layer stalls at once.
            val result = withTimeoutOrNull(75_000L) {
                repository.analyzePlantImages(bitmaps, organ, presetName, presetType, locationCtx = locationCtx)
            }
            _isLoading.value = false

            if (result == null) {
                _error.value = "L'analyse a pris trop de temps. Vérifiez votre connexion, puis réessayez."
                return@launch
            }

            result.onSuccess { analysis ->
                _lastAnalysis.value = analysis
                _selectedAnalysis.value = analysis
                incrementScanCountIfSignedIn()
                onCompleted(analysis.id)
            }.onFailure { exception ->
                Log.e("PlantiaViewModel", "API connection failed", exception)
                _error.value = AnalysisErrors.humanize(exception)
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

            val result = withTimeoutOrNull(75_000L) {
                repository.manuallyIdentifyPlant(queryName)
            }
            _isLoading.value = false

            if (result == null) {
                _error.value = "La création de la fiche a pris trop de temps. Vérifiez votre connexion, puis réessayez."
                return@launch
            }

            result.onSuccess { analysis ->
                _lastAnalysis.value = analysis
                _selectedAnalysis.value = analysis
                incrementScanCountIfSignedIn()
                onCompleted(analysis.id)
            }.onFailure { exception ->
                Log.e("PlantiaViewModel", "Manual plant registration failed", exception)
                _error.value = AnalysisErrors.humanize(exception)
            }
        }
    }

    /**
     * Best-effort increment of the current user's Firestore scanCount. Guests
     * and users on unconfigured Firebase builds get a silent no-op. Never blocks
     * the analysis result — it runs in its own coroutine on the viewModelScope.
     */
    private fun incrementScanCountIfSignedIn() {
        val state = authState.value
        if (state !is AuthState.Authenticated) return
        viewModelScope.launch {
            userRepo.incrementScanCount(state.uid)
        }
    }

    /**
     * User reports a wrong identification. We apply the correction right away, then
     * kick off a background botanical verification that enriches and confirms the
     * fiche — and the app remembers the correction for future scans.
     */
    fun submitCorrection(
        analysisId: String,
        correctedName: String,
        correctedScientificName: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.submitCorrection(analysisId, correctedName, correctedScientificName, note)
            // Reflect the immediate correction in the UI.
            _selectedAnalysis.value = repository.getAnalysisById(analysisId)
            // Verify + enrich in the background, then refresh again.
            repository.verifyCorrectedPlant(analysisId)
            _selectedAnalysis.value = repository.getAnalysisById(analysisId)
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
                newHistory.add("model" to "Désolé, je n'ai pas pu répondre. ${AnalysisErrors.humanize(exception)}")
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
