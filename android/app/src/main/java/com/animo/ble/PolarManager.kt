package com.animo.ble

import android.content.Context
import android.util.Log
import com.polar.androidcommunications.api.ble.model.DisInfo
import com.polar.androidcommunications.api.ble.model.gatt.client.ChargeState
import com.polar.androidcommunications.api.ble.model.gatt.client.PowerSourcesState
import com.polar.sdk.api.PolarBleApi
import com.polar.sdk.api.PolarBleApiCallback
import com.polar.sdk.api.PolarBleApiDefaultImpl
import com.polar.sdk.api.model.PolarDeviceInfo
import com.polar.sdk.api.model.PolarHealthThermometerData
import com.polar.sdk.api.model.PolarHrData
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID

class PolarManager(context: Context) {

    companion object {
        private const val TAG = "PolarManager"
    }

    // Connection states
    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        STREAMING
    }

    // Data classes for sensor output
    data class HrUpdate(
        val hr: Int,
        val contactStatus: Boolean,
        val rrsMs: List<Int> // R-R intervals in ms (same as PPI)
    )

    data class PpiUpdate(
        val ppiMs: Int,
        val errorEstimate: Int,
        val hr: Int,
        val blockerBit: Boolean,
        val skinContactStatus: Boolean,
        val skinContactSupported: Boolean
    )

    // State
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _connectedDeviceId = MutableStateFlow<String?>(null)
    val connectedDeviceId: StateFlow<String?> = _connectedDeviceId.asStateFlow()

    private val _batteryLevel = MutableStateFlow<Int?>(null)
    val batteryLevel: StateFlow<Int?> = _batteryLevel.asStateFlow()

    private val _streamingReady = MutableStateFlow(false)
    val streamingReady: StateFlow<Boolean> = _streamingReady.asStateFlow()

    // The Polar API instance
    private val api: PolarBleApi = PolarBleApiDefaultImpl.defaultImplementation(
        context.applicationContext,
        setOf(
            PolarBleApi.PolarBleSdkFeature.FEATURE_HR,
            PolarBleApi.PolarBleSdkFeature.FEATURE_POLAR_ONLINE_STREAMING,
            PolarBleApi.PolarBleSdkFeature.FEATURE_POLAR_SDK_MODE,
            PolarBleApi.PolarBleSdkFeature.FEATURE_BATTERY_INFO,
            PolarBleApi.PolarBleSdkFeature.FEATURE_DEVICE_INFO
        )
    )

    private var ppiDisposable: Disposable? = null
    private var hrDisposable: Disposable? = null

    init {
        api.setApiCallback(object : PolarBleApiCallback() {
            override fun blePowerStateChanged(powered: Boolean) {
                Log.d(TAG, "BLE power: $powered")
            }

            override fun deviceConnected(polarDeviceInfo: PolarDeviceInfo) {
                Log.d(TAG, "Connected: ${polarDeviceInfo.deviceId}")
                _connectedDeviceId.value = polarDeviceInfo.deviceId
                _connectionState.value = ConnectionState.CONNECTED
            }

            override fun deviceConnecting(polarDeviceInfo: PolarDeviceInfo) {
                Log.d(TAG, "Connecting: ${polarDeviceInfo.deviceId}")
                _connectionState.value = ConnectionState.CONNECTING
            }

            override fun deviceDisconnected(polarDeviceInfo: PolarDeviceInfo) {
                Log.d(TAG, "Disconnected: ${polarDeviceInfo.deviceId}")
                _connectedDeviceId.value = null
                _connectionState.value = ConnectionState.DISCONNECTED
                _streamingReady.value = false
                cleanupStreams()
            }

            override fun bleSdkFeatureReady(
                identifier: String,
                feature: PolarBleApi.PolarBleSdkFeature
            ) {
                Log.d(TAG, "Feature ready: $feature for $identifier")
                if (feature == PolarBleApi.PolarBleSdkFeature.FEATURE_POLAR_ONLINE_STREAMING) {
                    _streamingReady.value = true
                }
            }

            override fun disInformationReceived(
                identifier: String,
                uuid: UUID,
                value: String
            ) {
                Log.d(TAG, "DIS info: $uuid = $value")
            }

            override fun disInformationReceived(
                identifier: String,
                disInfo: DisInfo
            ) {
                Log.d(TAG, "DIS info: ${disInfo.key} = ${disInfo.value}")
            }

            override fun batteryLevelReceived(identifier: String, level: Int) {
                Log.d(TAG, "Battery: $level%")
                _batteryLevel.value = level
            }

            override fun batteryChargingStatusReceived(
                identifier: String,
                chargeState: ChargeState
            ) {
                Log.d(TAG, "Charge state: $chargeState")
            }

            override fun powerSourcesStateReceived(
                identifier: String,
                powerSourcesState: PowerSourcesState
            ) {
                Log.d(TAG, "Power sources: $powerSourcesState")
            }

            override fun hrNotificationReceived(
                identifier: String,
                data: PolarHrData.PolarHrSample
            ) {
                Log.d(TAG, "HR notification: ${data.hr}")
            }

            override fun bleSdkFeaturesReadiness(
                identifier: String,
                readyFeatures: List<PolarBleApi.PolarBleSdkFeature>,
                notReadyFeatures: List<PolarBleApi.PolarBleSdkFeature>
            ) {
                Log.d(TAG, "Features ready: $readyFeatures")
            }

            override fun htsNotificationReceived(
                identifier: String,
                data: PolarHealthThermometerData
            ) {
                Log.d(TAG, "HTS notification: $data")
            }
        })
    }

    /**
     * Search for nearby Polar devices.
     * Returns a Flow that emits discovered devices.
     */
    fun searchForDevices(): Flow<PolarDeviceInfo> = callbackFlow {
        val disposable = api.searchForDevice().subscribe(
            { deviceInfo ->
                trySend(deviceInfo)
            },
            { error ->
                Log.e(TAG, "Search error", error)
                close(error)
            },
            {
                close()
            }
        )

        awaitClose {
            disposable.dispose()
        }
    }

    /**
     * Connect to a Polar device by its device ID.
     * The device ID is the string printed on the sensor (e.g., "A0B1C2D3").
     */
    fun connectToDevice(deviceId: String) {
        _connectionState.value = ConnectionState.CONNECTING
        api.connectToDevice(deviceId)
    }

    /**
     * Disconnect from the currently connected device.
     */
    fun disconnect() {
        _connectedDeviceId.value?.let { deviceId ->
            api.disconnectFromDevice(deviceId)
        }
        cleanupStreams()
        _connectionState.value = ConnectionState.DISCONNECTED
        _connectedDeviceId.value = null
    }

    /**
     * Stream heart rate data from the connected device.
     * HR updates come roughly every 1 second.
     */
    fun streamHr(deviceId: String): Flow<HrUpdate> = callbackFlow {
        hrDisposable = api.startHrStreaming(deviceId).subscribe(
            { hrData: PolarHrData ->
                for (sample in hrData.samples) {
                    trySend(
                        HrUpdate(
                            hr = sample.hr,
                            contactStatus = sample.contactStatus,
                            rrsMs = sample.rrsMs
                        )
                    )
                }
            },
            { error ->
                Log.e(TAG, "HR stream error", error)
                close(error)
            },
            {
                close()
            }
        )

        awaitClose {
            hrDisposable?.dispose()
            hrDisposable = null
        }
    }

    /**
     * Start streaming PPI (pulse-to-pulse interval) data.
     * Note: First PPI data arrives ~25 seconds after starting the stream.
     */
    fun streamPpi(deviceId: String): Flow<List<PpiUpdate>> = callbackFlow {
        ppiDisposable = api.startPpiStreaming(deviceId).subscribe(
            { ppiData ->
                val updates = ppiData.samples.map { sample ->
                    PpiUpdate(
                        ppiMs = sample.ppi,
                        errorEstimate = sample.errorEstimate,
                        hr = sample.hr,
                        blockerBit = sample.blockerBit,
                        skinContactStatus = sample.skinContactStatus,
                        skinContactSupported = sample.skinContactSupported
                    )
                }
                trySend(updates)
            },
            { error ->
                Log.e(TAG, "PPI stream error", error)
                close(error)
            },
            {
                close()
            }
        )

        awaitClose {
            ppiDisposable?.dispose()
            ppiDisposable = null
        }
    }

    fun shutdown() {
        cleanupStreams()
        api.shutDown()
    }

    private fun cleanupStreams() {
        ppiDisposable?.dispose()
        ppiDisposable = null
        hrDisposable?.dispose()
        hrDisposable = null
    }
}
