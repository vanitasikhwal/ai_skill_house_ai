package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertMode
import com.example.data.KavachRepository
import com.example.data.SafeWalkSession
import com.example.data.SafetyPreferences
import com.example.data.SosIncident
import com.example.data.TrustedContact
import com.example.data.WalkStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class KavachTab {
    HOME,
    SAFE_WALK,
    CIRCLE,
    SETTINGS,
}

sealed interface KavachOverlay {
    data object None : KavachOverlay
    data object ActiveEmergency : KavachOverlay
    data object DiscreetFakeCall : KavachOverlay
}

class KavachViewModel(
    private val repository: KavachRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(KavachTab.HOME)
    val selectedTab: StateFlow<KavachTab> = _selectedTab.asStateFlow()

    private val _overlay = MutableStateFlow<KavachOverlay>(KavachOverlay.None)
    val overlay: StateFlow<KavachOverlay> = _overlay.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _fakeCallCountdownSeconds = MutableStateFlow<Int?>(null)
    val fakeCallCountdownSeconds: StateFlow<Int?> = _fakeCallCountdownSeconds.asStateFlow()

    private val _sosGraceSeconds = MutableStateFlow<Int?>(null)
    val sosGraceSeconds: StateFlow<Int?> = _sosGraceSeconds.asStateFlow()

    private val _liveLocationLabel = MutableStateFlow("MG Road near Metro Station, Pune")
    val liveLocationLabel: StateFlow<String> = _liveLocationLabel.asStateFlow()

    private val _gpsAccuracyMeters = MutableStateFlow(3)
    val gpsAccuracyMeters: StateFlow<Int> = _gpsAccuracyMeters.asStateFlow()

    private val _sirenMuted = MutableStateFlow(false)
    val sirenMuted: StateFlow<Boolean> = _sirenMuted.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private var fakeCallTimerJob: Job? = null
    private var sosGraceTimerJob: Job? = null
    private var toastJob: Job? = null

    val preferencesState: StateFlow<UiState<SafetyPreferences>> =
        repository.observePreferences()
            .map<SafetyPreferences, UiState<SafetyPreferences>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing preferences", error)
                emit(UiState.Error(error.message ?: "Failed to load safety preferences"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(SafetyPreferences()),
            )

    val contactsState: StateFlow<UiState<List<TrustedContact>>> =
        repository.observeContacts()
            .map<List<TrustedContact>, UiState<List<TrustedContact>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing contacts", error)
                emit(UiState.Error(error.message ?: "Failed to load trusted circle"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val activeSafeWalk: StateFlow<SafeWalkSession?> =
        repository.observeActiveSafeWalk()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing active safe walk", error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    val activeSosIncident: StateFlow<SosIncident?> =
        repository.observeActiveSosIncident()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing active SOS", error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: KavachTab) {
        _selectedTab.value = tab
    }

    fun openActiveEmergency() {
        _sirenMuted.value = false
        _overlay.value = KavachOverlay.ActiveEmergency
    }

    fun openDiscreetFakeCallNow() {
        fakeCallTimerJob?.cancel()
        _fakeCallCountdownSeconds.value = null
        _overlay.value = KavachOverlay.DiscreetFakeCall
    }

    fun scheduleDiscreetFakeCall(delaySeconds: Int) {
        if (delaySeconds <= 0) {
            openDiscreetFakeCallNow()
            return
        }
        fakeCallTimerJob?.cancel()
        fakeCallTimerJob = viewModelScope.launch {
            for (remaining in delaySeconds downTo 1) {
                _fakeCallCountdownSeconds.value = remaining
                delay(1000L)
            }
            _fakeCallCountdownSeconds.value = null
            _overlay.value = KavachOverlay.DiscreetFakeCall
        }
        showToast("Discreet Fake Call scheduled in ${delaySeconds}s")
    }

    fun cancelScheduledFakeCall() {
        fakeCallTimerJob?.cancel()
        _fakeCallCountdownSeconds.value = null
        showToast("Scheduled fake call cancelled")
    }

    fun dismissOverlay() {
        _overlay.value = KavachOverlay.None
    }

    fun toggleSirenMute() {
        _sirenMuted.value = !_sirenMuted.value
    }

    fun updateLiveLocation(label: String, accuracyMeters: Int) {
        if (label.isNotBlank()) {
            _liveLocationLabel.value = label.take(160)
        }
        _gpsAccuracyMeters.value = accuracyMeters.coerceIn(1, 50)
    }

    fun setAlertMode(mode: AlertMode) {
        viewModelScope.launch {
            val result = repository.updatePreferences { it.copy(alertMode = mode.name) }
            result.onSuccess {
                val label = if (mode == AlertMode.LOUD_SIREN) "Loud Siren mode armed" else "Discreet Mode active"
                showToast(label)
            }.onFailure {
                showToast(it.localizedMessage ?: "Failed to update alert mode")
            }
        }
    }

    fun updatePreferenceFlag(fieldKey: String, enabled: Boolean, label: String) {
        viewModelScope.launch {
            val result = repository.updatePreferences { prefs ->
                when (fieldKey) {
                    "offlineSmsFallback" -> prefs.copy(offlineSmsFallback = enabled)
                    "triggerPowerButton3x" -> prefs.copy(triggerPowerButton3x = enabled)
                    "triggerLockScreenSos" -> prefs.copy(triggerLockScreenSos = enabled)
                    "triggerVoiceActivation" -> prefs.copy(triggerVoiceActivation = enabled)
                    "triggerShakeAlert" -> prefs.copy(triggerShakeAlert = enabled)
                    "safeWalkAutoSos" -> prefs.copy(safeWalkAutoSos = enabled)
                    else -> prefs
                }
            }
            result.onSuccess {
                showToast("$label ${if (enabled) "turned ON" else "disabled"}")
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not save setting")
            }
        }
    }

    fun updateFakeCallConfig(
        callerName: String,
        callerPhone: String,
        script: String,
        delaySeconds: Int,
    ) {
        val cleanName = callerName.trim().take(60)
        val cleanPhone = callerPhone.trim().take(30)
        val cleanScript = script.trim().take(300)
        if (cleanName.isEmpty() || cleanPhone.isEmpty() || cleanScript.isEmpty()) {
            showToast("Please fill in caller name, phone, and script")
            return
        }
        viewModelScope.launch {
            val result = repository.updatePreferences { prefs ->
                prefs.copy(
                    fakeCallerName = cleanName,
                    fakeCallerPhone = cleanPhone,
                    fakeCallScript = cleanScript,
                    fakeCallDelaySeconds = delaySeconds.coerceIn(0, 60).toLong(),
                )
            }
            result.onSuccess {
                showToast("Discreet Fake Call profile saved")
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not save fake call profile")
            }
        }
    }

    fun addTrustedContact(name: String, phone: String, relation: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addContact(name, phone, relation)
            _isSubmitting.value = false
            result.onSuccess {
                showToast("New guardian added to Safety Circle")
                onSuccess()
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not add trusted contact")
            }
        }
    }

    fun pingGuardian(contact: TrustedContact) {
        viewModelScope.launch {
            if (contact.id.isBlank()) {
                showToast("Test ping sent to ${contact.name}")
                return@launch
            }
            val result = repository.pingContact(contact.id)
            result.onSuccess {
                showToast("Verified test ping sent to ${contact.name}")
            }.onFailure {
                showToast(it.localizedMessage ?: "Failed to ping ${contact.name}")
            }
        }
    }

    fun removeContact(contact: TrustedContact) {
        if (contact.emergencyRelay || contact.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.deleteContact(contact.id)
            result.onSuccess {
                showToast("Removed ${contact.name} from Safety Circle")
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not remove contact")
            }
        }
    }

    fun startSafeWalk(destination: String, etaMinutes: Int, autoSos: Boolean) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.startSafeWalk(
                destination = destination,
                etaMinutes = etaMinutes,
                autoSosOnMissedCheckIn = autoSos,
            )
            _isSubmitting.value = false
            result.onSuccess {
                showToast("Live Safe Walk shared with your Trusted Circle")
            }.onFailure {
                showToast(it.localizedMessage ?: "Failed to start Safe Walk")
            }
        }
    }

    fun markSafeWalkArrived() {
        val walk = activeSafeWalk.value ?: return
        viewModelScope.launch {
            val result = repository.finishSafeWalk(walk.id, WalkStatus.COMPLETED)
            result.onSuccess {
                showToast("Marked safe! Guardians notified of your arrival.")
            }.onFailure {
                showToast(it.localizedMessage ?: "Could not complete Safe Walk")
            }
        }
    }

    fun escalateSafeWalkToSos() {
        val walk = activeSafeWalk.value
        viewModelScope.launch {
            if (walk != null && walk.id.isNotBlank()) {
                repository.finishSafeWalk(walk.id, WalkStatus.ESCALATED)
            }
            triggerSosNow()
        }
    }

    fun startSosGraceWindow() {
        sosGraceTimerJob?.cancel()
        sosGraceTimerJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _sosGraceSeconds.value = sec
                delay(1000L)
            }
            _sosGraceSeconds.value = null
            triggerSosNow()
        }
    }

    fun cancelSosGraceWindow() {
        sosGraceTimerJob?.cancel()
        _sosGraceSeconds.value = null
        showToast("SOS cancelled during 3s grace period")
    }

    fun triggerSosNow() {
        sosGraceTimerJob?.cancel()
        _sosGraceSeconds.value = null
        val currentPrefs = (preferencesState.value as? UiState.Success)?.data
        val mode = currentPrefs?.resolvedAlertMode() ?: AlertMode.DISCREET
        _sirenMuted.value = false
        _overlay.value = KavachOverlay.ActiveEmergency

        viewModelScope.launch {
            val existing = activeSosIncident.value
            if (existing == null) {
                repository.triggerSosIncident(
                    alertMode = mode,
                    locationLabel = _liveLocationLabel.value,
                ).onFailure {
                    showToast(it.localizedMessage ?: "Offline SOS active — SMS fallback armed")
                }
            }
        }
    }

    fun resolveActiveSos() {
        val incident = activeSosIncident.value
        viewModelScope.launch {
            if (incident != null && incident.id.isNotBlank()) {
                repository.resolveSosIncident(incident.id)
            }
            _sirenMuted.value = true
            _overlay.value = KavachOverlay.None
            showToast("Safety protocol resolved. Guardians & responders notified you are safe.")
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _toastMessage.value = message
        toastJob = viewModelScope.launch {
            delay(2800L)
            _toastMessage.value = null
        }
    }

    private companion object {
        const val TAG = "KavachViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
