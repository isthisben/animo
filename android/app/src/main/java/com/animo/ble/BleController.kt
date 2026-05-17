package com.animo.ble

import android.content.Context
import android.util.Log
import com.animo.data.models.SensorState
import com.animo.hrv.HrvCalculator
import com.animo.hrv.StressScorer
import com.polar.sdk.api.model.PolarDeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Application-scoped BLE pipeline. Owns PolarManager + HrvCalculator +
 * StressScorer and pumps PPI/HR into a single SensorState StateFlow.
 *
 * Lives on AnimoApp — survives Activity death so a foreground service can
 * keep streaming with the screen off. The ViewModel becomes a thin proxy.
 *
 * Sacred files (PolarManager / HrvCalculator / StressScorer / SensorState)
 * are unchanged; this is purely an ownership lift out of the ViewModel.
 */
class BleController(context: Context) {

    companion object {
        private const val TAG = "BleController"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val polarManager = PolarManager(context.applicationContext)
    private val hrvCalculator = HrvCalculator()
    private val stressScorer = StressScorer()

    private val _sensorState = MutableStateFlow(SensorState())
    val sensorState: StateFlow<SensorState> = _sensorState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<PolarDeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<PolarDeviceInfo>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var scanJob: Job? = null
    private var streamJob: Job? = null

    init {
        // Connection state → SensorState
        scope.launch {
            polarManager.connectionState.collect { state ->
                _sensorState.update {
                    it.copy(
                        isConnected = state == PolarManager.ConnectionState.CONNECTED
                                || state == PolarManager.ConnectionState.STREAMING,
                        isStreaming = state == PolarManager.ConnectionState.STREAMING,
                        deviceId = polarManager.connectedDeviceId.value,
                    )
                }
            }
        }

        // Wait for streaming feature to become ready, then start
        scope.launch {
            polarManager.streamingReady.collect { ready ->
                if (ready) {
                    polarManager.connectedDeviceId.value?.let { startStreaming(it) }
                }
            }
        }

        scope.launch {
            polarManager.batteryLevel.collect { level ->
                _sensorState.update { it.copy(batteryLevel = level) }
            }
        }
    }

    fun startScan() {
        _discoveredDevices.value = emptyList()
        _isScanning.value = true

        scanJob?.cancel()
        scanJob = scope.launch {
            polarManager.searchForDevices()
                .catch { e ->
                    Log.e(TAG, "Scan failed", e)
                    _isScanning.value = false
                }
                .collect { device ->
                    val current = _discoveredDevices.value.toMutableList()
                    if (current.none { it.deviceId == device.deviceId }) {
                        current.add(device)
                        _discoveredDevices.value = current
                    }
                }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _isScanning.value = false
    }

    fun connectToDevice(deviceId: String) {
        stopScan()
        polarManager.connectToDevice(deviceId)
    }

    fun disconnect() {
        streamJob?.cancel()
        streamJob = null
        hrvCalculator.clear()
        polarManager.disconnect()
        _sensorState.value = SensorState()
    }

    /**
     * Tear down everything. Call from process termination paths only — a
     * normal Activity death must NOT call this, otherwise we lose the whole
     * point of moving off the ViewModel.
     */
    fun shutdown() {
        polarManager.shutdown()
        scope.coroutineContext[Job]?.cancel()
    }

    private fun startStreaming(deviceId: String) {
        streamJob?.cancel()
        _sensorState.update { it.copy(isWarmingUp = true) }

        // Stream HR
        scope.launch {
            polarManager.streamHr(deviceId)
                .catch { e -> Log.e(TAG, "HR stream error", e) }
                .collect { hr ->
                    _sensorState.update { it.copy(currentHr = hr.hr) }

                    if (hr.rrsMs.isNotEmpty()) {
                        hrvCalculator.addSamples(hr.rrsMs, System.currentTimeMillis())
                        updateHrvMetrics()
                    }
                }
        }

        // Stream PPI for accurate HRV
        streamJob = scope.launch {
            polarManager.streamPpi(deviceId)
                .catch { e -> Log.e(TAG, "PPI stream error", e) }
                .collect { ppiUpdates ->
                    _sensorState.update { it.copy(isWarmingUp = false) }

                    for (ppi in ppiUpdates) {
                        hrvCalculator.addSampleWithQuality(
                            ppiMs = ppi.ppiMs,
                            timestampMs = System.currentTimeMillis(),
                            blocked = ppi.blockerBit,
                        )
                    }
                    updateHrvMetrics()
                }
        }
    }

    private fun updateHrvMetrics() {
        val result = hrvCalculator.calculate() ?: return
        val stress = stressScorer.score(result.rmssd)

        _sensorState.update {
            it.copy(
                rmssd = result.rmssd,
                sdnn = result.sdnn,
                stressScore = stress.score,
                stressLabel = stress.level.label,
                ppiSampleCount = result.sampleCount,
                recoverySlope = result.recoverySlope,
                respirationRate = result.respirationRate,
                signalQuality = result.signalQuality,
            )
        }
    }
}
