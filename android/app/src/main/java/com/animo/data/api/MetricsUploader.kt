package com.animo.data.api

import android.util.Log
import com.animo.ble.BleController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Uploads computed HRV/stress windows to the Animo backend.
 *
 * Application-scoped (created by [com.animo.AnimoApp]) — it runs for the life
 * of the process, so uploads keep flowing during a screen-off shift exactly
 * like the BleController + foreground service it observes.
 *
 * Design:
 *  - One coroutine on Dispatchers.IO ticks every UPLOAD_INTERVAL_MS.
 *  - Each tick reads the current [SensorState] from [BleController]. It never
 *    writes BLE state and never blocks the UI — the app's screens stay driven
 *    by the local SensorState regardless of backend reachability.
 *  - Connected + no session yet  -> create a backend session (after a
 *    best-effort shift join).
 *  - Connected + session + real data -> upload the latest window.
 *  - Disconnected -> drop the session id so the next connect starts fresh.
 *  - Any network failure is logged and simply retried on the next tick.
 *
 * No real auth yet: everything is uploaded under the hardcoded demo nurse /
 * demo shift in [BackendConfig].
 */
class MetricsUploader(
    private val bleController: BleController,
    private val api: AnimoApi = ApiClient.api,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null

    @Volatile private var sessionId: String? = null
    @Volatile private var joinedShift = false

    fun start() {
        if (loopJob?.isActive == true) return
        loopJob = scope.launch {
            Log.i(TAG, "metrics uploader started")
            while (isActive) {
                try {
                    tick()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    Log.w(TAG, "upload tick failed: ${e.message}")
                }
                delay(BackendConfig.UPLOAD_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
        Log.i(TAG, "metrics uploader stopped")
    }

    private suspend fun tick() {
        val state = bleController.sensorState.value

        if (!state.isConnected) {
            if (sessionId != null) {
                Log.i(TAG, "sensor disconnected — backend session ended")
                sessionId = null
            }
            return
        }

        if (sessionId == null) {
            ensureSession(state.deviceId)
            return  // first upload happens next tick, once a session exists
        }

        // Skip warmup — ppiSampleCount is 0 until real PPI windows exist, and
        // uploading a placeholder stress=0 would pollute the team aggregate.
        if (state.ppiSampleCount <= 0) return

        val accepted = api.uploadMetrics(
            sessionId!!,
            MetricsBatch(
                listOf(
                    MetricSample(
                        timestamp = Instant.now().toString(),
                        rmssd = state.rmssd,
                        sdnn = state.sdnn,
                        heartRate = state.currentHr,
                        stressScore = state.stressScore,
                        signalQuality = state.signalQuality,
                    )
                )
            ),
        )
        Log.d(TAG, "uploaded window — stress=${state.stressScore} accepted=${accepted.accepted}")
    }

    private suspend fun ensureSession(deviceId: String?) {
        if (!joinedShift) {
            try {
                api.joinShift(
                    BackendConfig.DEMO_SHIFT_ID,
                    JoinShiftRequest(userId = BackendConfig.DEMO_USER_ID),
                )
                joinedShift = true
            } catch (e: Exception) {
                Log.w(TAG, "joinShift failed (non-fatal, continuing): ${e.message}")
            }
        }

        val session = api.createSession(
            CreateSessionRequest(
                userId = BackendConfig.DEMO_USER_ID,
                shiftId = BackendConfig.DEMO_SHIFT_ID,
                deviceId = deviceId,
            )
        )
        sessionId = session.sessionId
        Log.i(TAG, "backend session created: ${session.sessionId}")
    }

    companion object {
        private const val TAG = "MetricsUploader"
    }
}
