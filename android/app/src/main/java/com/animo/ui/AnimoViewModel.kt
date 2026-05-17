package com.animo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.animo.AnimoApp
import com.animo.ble.BleController
import com.animo.ble.BleSessionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Thin proxy over the Application-scoped [BleController]. Holds nothing
 * BLE-related itself — owning the pipeline here would tie it to the Activity
 * lifecycle, which is exactly what the foreground service is here to avoid.
 *
 * Connect/disconnect route through [BleSessionService] so the OS treats the
 * process as foreground for the duration of the session and Doze cannot kill
 * the BLE socket while the screen is locked.
 *
 * Scanning bypasses the service — it is short-lived (seconds), explicitly
 * user-initiated, and only happens while the app is foregrounded anyway.
 *
 * The only state owned by the ViewModel is the manual-device-id text input,
 * which is purely UI ephemera and dies happily with the activity.
 */
class AnimoViewModel(application: Application) : AndroidViewModel(application) {

    private val app: AnimoApp = application as AnimoApp
    private val controller: BleController = app.bleController

    val sensorState = controller.sensorState
    val discoveredDevices = controller.discoveredDevices
    val isScanning = controller.isScanning

    private val _manualDeviceId = MutableStateFlow("")
    val manualDeviceId: StateFlow<String> = _manualDeviceId.asStateFlow()

    fun updateManualDeviceId(id: String) {
        _manualDeviceId.value = id.uppercase().filter { it.isLetterOrDigit() }
    }

    fun startScan() = controller.startScan()
    fun stopScan() = controller.stopScan()

    fun connectToDevice(deviceId: String) {
        controller.stopScan()
        BleSessionService.start(app, deviceId)
    }

    fun connectManual() {
        val id = _manualDeviceId.value
        if (id.isNotBlank()) connectToDevice(id)
    }

    fun disconnect() {
        BleSessionService.stop(app)
    }

    // Intentionally no override of onCleared() that shuts down the controller —
    // Activity death must NOT tear down the BLE pipeline. Only process death
    // (where AnimoApp is dropped too) ends a session, via foreground service.
}
