package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.CrowdStatus
import com.example.data.models.LiveBusLocation
import com.example.data.repository.LiveBusRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LiveBusesUiState {
    data object Loading : LiveBusesUiState
    data class Success(val buses: List<LiveBusLocation>) : LiveBusesUiState
    data class Error(val message: String) : LiveBusesUiState
}

class LiveMapViewModel(
    private val repository: LiveBusRepository,
    val currentUserId: String
) : ViewModel() {

    val liveBusesState: StateFlow<LiveBusesUiState> = repository.observeLiveBuses()
        .map<List<LiveBusLocation>, LiveBusesUiState> { list ->
            val sorted = list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            LiveBusesUiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing live bus locations", rootError)
            emit(LiveBusesUiState.Error(rootError.localizedMessage ?: "Не вдалося завантажити живу карту"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LiveBusesUiState.Loading
        )

    private val _busNumberInput = MutableStateFlow("")
    val busNumberInput: StateFlow<String> = _busNumberInput.asStateFlow()

    private val _filterBusNumber = MutableStateFlow("")
    val filterBusNumber: StateFlow<String> = _filterBusNumber.asStateFlow()

    private val _selectedCrowdStatus = MutableStateFlow<String?>(null)
    val selectedCrowdStatus: StateFlow<String?> = _selectedCrowdStatus.asStateFlow()

    private val _isSharing = MutableStateFlow(false)
    val isSharing: StateFlow<Boolean> = _isSharing.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _myLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val myLocation: StateFlow<Pair<Double, Double>?> = _myLocation.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private var lastDisplayName: String? = null

    /**
     * Strictly numeric input (digits only, up to 4 digits: 1..9999).
     */
    fun onBusNumberInputChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        _busNumberInput.value = digitsOnly
        _errorBanner.value = null
    }

    fun onFilterBusNumberChange(raw: String) {
        _filterBusNumber.value = raw.filter { it.isDigit() }.take(4)
    }

    fun onCrowdStatusSelected(status: String?, displayName: String?) {
        val next = if (_selectedCrowdStatus.value == status) null else status?.takeIf { it in CrowdStatus.ALLOWED }
        _selectedCrowdStatus.value = next
        if (!displayName.isNullOrBlank()) {
            lastDisplayName = displayName
        }
        // Immediately push status update if currently broadcasting with known GPS coordinates
        val loc = _myLocation.value
        if (_isSharing.value && loc != null) {
            publishLocation(loc.first, loc.second, lastDisplayName)
        }
    }

    fun validateAndStartSharing(): Boolean {
        val parsed = _busNumberInput.value.toLongOrNull()
        if (parsed == null || parsed !in 1L..9999L) {
            _errorBanner.value = "Введіть коректний числовий номер автобуса (від 1 до 9999)"
            return false
        }
        _errorBanner.value = null
        _isSharing.value = true
        _statusBanner.value = "Отримуємо GPS для автобуса №$parsed…"
        return true
    }

    fun publishLocation(latitude: Double, longitude: Double, displayName: String?) {
        _myLocation.value = latitude to longitude
        if (!displayName.isNullOrBlank()) {
            lastDisplayName = displayName
        }
        if (!_isSharing.value) return
        val busNum = _busNumberInput.value.toLongOrNull() ?: return
        if (busNum !in 1L..9999L) return

        val status = _selectedCrowdStatus.value
        viewModelScope.launch {
            _isPublishing.value = true
            val result = repository.publishLocation(
                busNumber = busNum,
                latitude = latitude,
                longitude = longitude,
                displayName = lastDisplayName ?: displayName,
                crowdStatus = status
            )
            _isPublishing.value = false
            result.onSuccess {
                _errorBanner.value = null
                val statusLabel = CrowdStatus.labelUk(status)
                _statusBanner.value = if (statusLabel != null) {
                    "Транслюється: автобус №$busNum • $statusLabel"
                } else {
                    "Транслюється: автобус №$busNum"
                }
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Помилка оновлення геопозиції"
            }
        }
    }

    fun stopSharing() {
        _isSharing.value = false
        _statusBanner.value = null
        viewModelScope.launch {
            val result = repository.stopSharing()
            result.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Не вдалося зупинити трансляцію"
            }
        }
    }

    suspend fun stopSharingSuspend() {
        _isSharing.value = false
        _statusBanner.value = null
        repository.stopSharing()
    }

    fun reportLocationError(message: String) {
        _isSharing.value = false
        _statusBanner.value = null
        _errorBanner.value = message
    }

    fun clearError() {
        _errorBanner.value = null
    }

    companion object {
        private const val TAG = "LiveMapViewModel"
    }
}
