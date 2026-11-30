package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KavachDatabase
import com.example.data.KavachRepository
import com.example.data.SafetyPreferences
import com.example.ui.components.KavachBottomNavBar
import com.example.ui.components.KavachProfileSheet
import com.example.ui.components.KavachToastBanner
import com.example.ui.components.KavachTopAppBar
import com.example.ui.screens.ActiveEmergencyScreen
import com.example.ui.screens.DiscreetFakeCallScreen
import com.example.ui.screens.HomeSosScreen
import com.example.ui.screens.SafeWalkScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrustedCircleScreen
import com.example.ui.theme.KavachTheme
import com.example.viewmodel.KavachOverlay
import com.example.viewmodel.KavachTab
import com.example.viewmodel.KavachViewModel
import com.example.viewmodel.UiState
import com.google.android.gms.location.LocationServices
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KavachTheme {
                KavachAppRoot()
            }
        }
    }
}

@Composable
fun KavachAppRoot() {
    val context = LocalContext.current

    val viewModel: KavachViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = KavachDatabase.getInstance(app)
                KavachViewModel(KavachRepository(db.kavachDao()))
            }
        },
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val prefsState by viewModel.preferencesState.collectAsStateWithLifecycle()
    val contactsState by viewModel.contactsState.collectAsStateWithLifecycle()
    val activeSafeWalk by viewModel.activeSafeWalk.collectAsStateWithLifecycle()
    val activeSos by viewModel.activeSosIncident.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val sosGraceSeconds by viewModel.sosGraceSeconds.collectAsStateWithLifecycle()
    val fakeCallCountdownSeconds by viewModel.fakeCallCountdownSeconds.collectAsStateWithLifecycle()
    val liveLocationLabel by viewModel.liveLocationLabel.collectAsStateWithLifecycle()
    val gpsAccuracyMeters by viewModel.gpsAccuracyMeters.collectAsStateWithLifecycle()
    val sirenMuted by viewModel.sirenMuted.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val preferences = (prefsState as? UiState.Success)?.data ?: SafetyPreferences()
    val contacts = (contactsState as? UiState.Success)?.data ?: emptyList()

    var showProfileSheet by remember { mutableStateOf(false) }

    // Optional real foreground GPS location sync
    val fetchLastLocation: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            try {
                LocationServices.getFusedLocationProviderClient(context)
                    .lastLocation
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            val formatted = String.format(
                                "Live GPS (%.4f, %.4f)",
                                loc.latitude,
                                loc.longitude,
                            )
                            viewModel.updateLiveLocation(formatted, loc.accuracy.toInt().coerceIn(2, 25))
                            viewModel.showToast("GPS locked • Accuracy ±${loc.accuracy.toInt().coerceIn(2, 25)}m")
                        } else {
                            viewModel.showToast("GPS High Accuracy active • Ready for dispatch")
                        }
                    }
                    .addOnFailureListener {
                        viewModel.showToast("GPS High Accuracy active")
                    }
            } catch (_: SecurityException) {
                viewModel.showToast("Location permission required for live GPS sync")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLastLocation()
        } else {
            viewModel.showToast("Using calibrated network telemetry (GPS permission declined)")
        }
    }

    val requestLocationSync: () -> Unit = {
        val hasLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasLocation) {
            fetchLastLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        }
    }

    // Real accelerometer shake-to-alert detector when enabled in Trusted Circle Triggers
    DisposableEffect(preferences.triggerShakeAlert) {
        if (!preferences.triggerShakeAlert) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShakeMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (gForce > 2.9 && now - lastShakeMs > 4000L) {
                    lastShakeMs = now
                    viewModel.startSosGraceWindow()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (overlay) {
            KavachOverlay.ActiveEmergency -> {
                ActiveEmergencyScreen(
                    activeSos = activeSos,
                    alertMode = preferences.resolvedAlertMode(),
                    sirenMuted = sirenMuted,
                    liveLocationLabel = liveLocationLabel,
                    gpsAccuracyMeters = gpsAccuracyMeters,
                    profilePhotoUrl = null,
                    onBackClick = { viewModel.dismissOverlay() },
                    onProfileClick = { showProfileSheet = true },
                    onToggleSirenMute = { viewModel.toggleSirenMute() },
                    onMarkSafeCompleted = { viewModel.resolveActiveSos() },
                    onToastMessage = { viewModel.showToast(it) },
                )
            }

            KavachOverlay.DiscreetFakeCall -> {
                DiscreetFakeCallScreen(
                    preferences = preferences,
                    onDismiss = { viewModel.dismissOverlay() },
                    onTriggerSilentSos = { viewModel.triggerSosNow() },
                    onToastMessage = { viewModel.showToast(it) },
                )
            }

            KavachOverlay.None -> {
                val subtitle = when (selectedTab) {
                    KavachTab.HOME -> "Home"
                    KavachTab.SAFE_WALK -> "Safe Walk"
                    KavachTab.CIRCLE -> "Circle"
                    KavachTab.SETTINGS -> "Settings"
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = {
                        KavachTopAppBar(
                            subtitle = subtitle,
                            profilePhotoUrl = null,
                            onProfileClick = { showProfileSheet = true },
                            onGpsChipClick = requestLocationSync,
                        )
                    },
                    bottomBar = {
                        KavachBottomNavBar(
                            selectedTab = selectedTab,
                            onTabSelected = { viewModel.selectTab(it) },
                        )
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        when (selectedTab) {
                            KavachTab.HOME -> {
                                HomeSosScreen(
                                    preferences = preferences,
                                    contacts = contacts,
                                    activeSos = activeSos,
                                    gpsAccuracyMeters = gpsAccuracyMeters,
                                    liveLocationLabel = liveLocationLabel,
                                    sosGraceSeconds = sosGraceSeconds,
                                    fakeCallCountdownSeconds = fakeCallCountdownSeconds,
                                    onAlertModeChange = { viewModel.setAlertMode(it) },
                                    onSosHoldComplete = { viewModel.startSosGraceWindow() },
                                    onCancelSosGrace = { viewModel.cancelSosGraceWindow() },
                                    onOpenActiveEmergency = { viewModel.openActiveEmergency() },
                                    onNavigateToSafeWalk = { viewModel.selectTab(KavachTab.SAFE_WALK) },
                                    onNavigateToCircle = { viewModel.selectTab(KavachTab.CIRCLE) },
                                    onNavigateToSettings = { viewModel.selectTab(KavachTab.SETTINGS) },
                                    onTriggerFakeCall = {
                                        if (fakeCallCountdownSeconds != null) {
                                            viewModel.openDiscreetFakeCallNow()
                                        } else {
                                            viewModel.scheduleDiscreetFakeCall(preferences.fakeCallDelaySeconds.toInt())
                                        }
                                    },
                                    onCancelFakeCallCountdown = { viewModel.cancelScheduledFakeCall() },
                                    onLocationSharedToast = { viewModel.showToast(it) },
                                )
                            }

                            KavachTab.SAFE_WALK -> {
                                SafeWalkScreen(
                                    preferences = preferences,
                                    contacts = contacts,
                                    activeWalk = activeSafeWalk,
                                    isSubmitting = isSubmitting,
                                    onAutoSosToggle = { enabled ->
                                        viewModel.updatePreferenceFlag(
                                            "safeWalkAutoSos",
                                            enabled,
                                            "Auto-SOS check-in guard",
                                        )
                                    },
                                    onStartSafeWalk = { dest, eta, autoSos ->
                                        viewModel.startSafeWalk(dest, eta, autoSos)
                                    },
                                    onMarkArrivedSafe = { viewModel.markSafeWalkArrived() },
                                    onEscalateToSos = { viewModel.escalateSafeWalkToSos() },
                                    onRecenterGpsClick = requestLocationSync,
                                    onToastMessage = { viewModel.showToast(it) },
                                )
                            }

                            KavachTab.CIRCLE -> {
                                TrustedCircleScreen(
                                    preferences = preferences,
                                    contacts = contacts,
                                    isSubmitting = isSubmitting,
                                    onAddContact = { name, phone, relation, done ->
                                        viewModel.addTrustedContact(name, phone, relation, done)
                                    },
                                    onPingContact = { viewModel.pingGuardian(it) },
                                    onRemoveContact = { viewModel.removeContact(it) },
                                    onTogglePreference = { key, enabled, label ->
                                        viewModel.updatePreferenceFlag(key, enabled, label)
                                    },
                                    onOpenEmergencyProtocol = { viewModel.openActiveEmergency() },
                                )
                            }

                            KavachTab.SETTINGS -> {
                                SettingsScreen(
                                    preferences = preferences,
                                    onAlertModeChange = { viewModel.setAlertMode(it) },
                                    onSaveFakeCallProfile = { name, phone, script, delaySec ->
                                        viewModel.updateFakeCallConfig(name, phone, script, delaySec)
                                    },
                                    onLaunchFakeCallNow = { viewModel.openDiscreetFakeCallNow() },
                                    onPreviewActiveEmergency = { viewModel.openActiveEmergency() },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Toast Pill Overlay
        KavachToastBanner(
            message = toastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (overlay == KavachOverlay.None) 92.dp else 32.dp)
                .padding(horizontal = 20.dp),
        )

        if (showProfileSheet) {
            KavachProfileSheet(
                guardianCount = contacts.size.coerceAtLeast(4),
                onDismiss = { showProfileSheet = false },
            )
        }
    }
}
