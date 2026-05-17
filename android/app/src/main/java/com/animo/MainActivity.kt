package com.animo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animo.data.models.LogCategory
import com.animo.data.models.demoSensorState
import com.animo.nfc.NfcLogManager
import com.animo.ui.AnimoViewModel
import com.animo.ui.ConnectScreen
import com.animo.ui.IntroScreen
import com.animo.ui.MainShell
import com.animo.ui.OnboardingScreen
import com.animo.ui.components.LogBindSheet
import com.animo.ui.components.ScanLoggedPill
import com.animo.ui.theme.AnimoTheme
import kotlinx.coroutines.launch

/**
 * Top-level routing — onboarding → connect → main shell — plus NFC scan
 * dispatch that overlays the bind sheet / logged pill above any screen.
 */
class MainActivity : ComponentActivity() {

    private lateinit var nfc: NfcLogManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* permissions granted or denied — UI handles state */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfc = NfcLogManager(this)

        // If launched cold via NFC tap, the intent is on the activity at startup.
        nfc.handleIntent(intent)

        requestBlePermissions()

        setContent {
            AnimoTheme {
                AppRoot(nfc = nfc, app = application as AnimoApp)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfc.enableForegroundDispatch(this)
    }

    override fun onPause() {
        super.onPause()
        nfc.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        nfc.handleIntent(intent)
    }

    private fun requestBlePermissions() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            // Android 11 and below
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }

        // POST_NOTIFICATIONS — required on Android 13+ for the foreground
        // service notification to actually appear. The service still runs
        // foreground without it (Android does not kill us), but the user
        // has no visible way to stop it, which is a worse UX than asking.
        // minSdk = 33 so no SDK_INT branch needed.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }
}

@androidx.compose.runtime.Composable
private fun AppRoot(nfc: NfcLogManager, app: AnimoApp) {
    val viewModel: AnimoViewModel = viewModel()
    val sensorState by viewModel.sensorState.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val manualDeviceId by viewModel.manualDeviceId.collectAsState()

    // Persistent name + first-emission flag. We use a "loading" sentinel so a
    // returning user with a saved name doesn't flash the onboarding screen
    // for a frame while DataStore catches up.
    val nameState = produceState<NameLoad>(initialValue = NameLoad.Loading) {
        app.nameRepo.userName.collect { value = NameLoad.Loaded(it) }
    }
    val introSeenState = produceState<Boolean?>(initialValue = null) {
        app.nameRepo.introSeen.collect { value = it }
    }

    var sensorBypassed by rememberSaveable { mutableStateOf(false) }
    var demoMode by rememberSaveable { mutableStateOf(false) }

    val effectiveState = if (demoMode) demoSensorState() else sensorState

    val scope = rememberCoroutineScope()

    // ─── NFC scan state ──────────────────────────────────────
    var bindUid by remember { mutableStateOf<String?>(null) }
    var loggedCategory by remember { mutableStateOf<LogCategory?>(null) }
    var pendingInterventionId by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(nfc) {
        nfc.scans.collect { uid ->
            val cat = app.logScanRepo.categoryFor(uid)
            if (cat == null) {
                bindUid = uid
                vibrate(context, light = true)
            } else {
                app.logScanRepo.recordScan(uid, cat)
                loggedCategory = cat
                vibrate(context, light = false)
            }
        }
    }

    // Block render until we know whether a name + intro flag are on disk.
    val loaded = nameState.value as? NameLoad.Loaded ?: return
    val introSeen = introSeenState.value ?: return
    val userName = loaded.name

    val needsOnboarding = userName.isNullOrBlank() && !demoMode
    val needsIntro = !needsOnboarding && !introSeen && !demoMode

    when {
        needsOnboarding -> {
            OnboardingScreen(onContinue = { name ->
                scope.launch { app.nameRepo.setName(name) }
            })
        }

        needsIntro -> {
            IntroScreen(
                name = userName,
                onComplete = { scope.launch { app.nameRepo.markIntroSeen() } },
            )
        }

        effectiveState.isConnected || sensorBypassed || demoMode -> {
            MainShell(
                sensorState = effectiveState,
                userName = if (demoMode) "Sarah" else userName,
                onDisconnect = {
                    if (demoMode) {
                        demoMode = false
                    } else {
                        viewModel.disconnect()
                        sensorBypassed = true
                    }
                },
                onReconnect = {
                    demoMode = false
                    sensorBypassed = false
                },
                pendingInterventionId = pendingInterventionId,
                onPendingHandled = { pendingInterventionId = null },
            )
        }

        else -> {
            ConnectScreen(
                discoveredDevices = discoveredDevices,
                isScanning = isScanning,
                manualDeviceId = manualDeviceId,
                onManualIdChange = viewModel::updateManualDeviceId,
                onScanClick = viewModel::startScan,
                onStopScan = viewModel::stopScan,
                onDeviceClick = viewModel::connectToDevice,
                onManualConnect = viewModel::connectManual,
                onSkip = { sensorBypassed = true },
                onTryDemo = { demoMode = true },
            )
        }
    }

    // ─── NFC overlays (above any screen) ────────────────────
    val uid = bindUid
    if (uid != null) {
        LogBindSheet(
            tagUid = uid,
            onDismiss = { bindUid = null },
            onBind = { cat ->
                scope.launch {
                    app.logScanRepo.bind(uid, cat)
                    app.logScanRepo.recordScan(uid, cat)
                }
                bindUid = null
                loggedCategory = cat
                vibrate(context, light = false)
            },
        )
    }

    ScanLoggedPill(
        visible = loggedCategory != null,
        category = loggedCategory,
        onDismiss = { loggedCategory = null },
        onRunIntervention = { id ->
            pendingInterventionId = id
            // If user is mid-Connect (sensor not paired and no bypass), drop them
            // into the offline shell so the intervention can run.
            if (!effectiveState.isConnected && !sensorBypassed && !demoMode) {
                sensorBypassed = true
            }
        },
    )
}

/** Simple sealed class for "loading vs loaded(value)" so onboarding doesn't flash. */
private sealed interface NameLoad {
    data object Loading : NameLoad
    data class Loaded(val name: String?) : NameLoad
}

/**
 * Single small haptic on bind / scan. We use VibrationEffect so we get nicer
 * fidelity than the deprecated `vibrate(long)` call. `light` = the bind-sheet
 * preview tap, otherwise = the actual record-confirm bump.
 */
private fun vibrate(context: android.content.Context, light: Boolean) {
    val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
        val mgr = context.getSystemService(VibratorManager::class.java)
        mgr?.defaultVibrator ?: return
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java) ?: return
    }
    if (!vibrator.hasVibrator()) return
    val effect = if (light) {
        VibrationEffect.createOneShot(20L, VibrationEffect.DEFAULT_AMPLITUDE)
    } else {
        VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE)
    }
    vibrator.vibrate(effect)
}
