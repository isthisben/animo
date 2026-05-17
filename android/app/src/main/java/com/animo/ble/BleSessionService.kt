package com.animo.ble

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.animo.AnimoApp
import com.animo.MainActivity
import com.animo.R
import com.animo.data.models.SensorState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the BLE pipeline alive across screen-off
 * periods. Holds no BLE state itself — it only owns the persistent
 * notification and forwards lifecycle to the Application-scoped
 * [BleController].
 *
 * Without this, Android's Doze mode kills the BLE socket within ~10–30 min
 * of the screen locking, which is fine for a demo but breaks any real
 * shift use. With this, the OS treats the process as foreground-equivalent
 * for the duration of the session.
 *
 * Lifecycle:
 *   ConnectScreen → [start] with deviceId → service goes foreground,
 *     calls bleController.connectToDevice(deviceId), starts piping state
 *     into the notification body.
 *   EmberScreen disconnect → [stop] → bleController.disconnect, service
 *     leaves foreground, stopSelf.
 */
class BleSessionService : android.app.Service() {

    companion object {
        private const val TAG = "BleSessionService"

        const val ACTION_CONNECT = "com.animo.ble.action.CONNECT"
        const val ACTION_STOP = "com.animo.ble.action.STOP"
        const val EXTRA_DEVICE_ID = "deviceId"

        /** Convenience: ask the service to connect to [deviceId]. */
        fun start(context: android.content.Context, deviceId: String) {
            val intent = Intent(context, BleSessionService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_DEVICE_ID, deviceId)
            }
            // Required from background contexts on API 26+; safe on all paths.
            context.startForegroundService(intent)
        }

        /** Convenience: ask the service to disconnect and shut down. */
        fun stop(context: android.content.Context) {
            val intent = Intent(context, BleSessionService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var stateJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "onCreate")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> handleConnect(intent.getStringExtra(EXTRA_DEVICE_ID))
            ACTION_STOP -> handleStop()
            else -> {
                // Service was restarted by the system after process death.
                // We have no device id to reconnect with — just leave a
                // placeholder notification and wait for an explicit Connect
                // intent (or stopSelf if the activity never rebinds).
                startForegroundWith(buildNotification("Idle", "No active session"))
            }
        }
        // START_NOT_STICKY: if the system kills us, don't auto-restart with
        // a null intent. We'd have no device id to reconnect with anyway —
        // auto-reconnect (#15) will handle restart properly.
        return START_NOT_STICKY
    }

    private fun handleConnect(deviceId: String?) {
        val app = applicationContext as AnimoApp
        val controller = app.bleController

        // Start foreground IMMEDIATELY — Android gives ~5s before it kills
        // the service for not calling startForeground in time.
        startForegroundWith(buildNotification("Animo · active shift", "Connecting…"))

        if (deviceId.isNullOrBlank()) {
            Log.w(TAG, "ACTION_CONNECT with no deviceId — leaving service idle")
            return
        }

        Log.i(TAG, "Connecting to $deviceId")
        controller.connectToDevice(deviceId)

        // Pipe the live sensor state into the notification body. collectLatest
        // so a fast burst of updates doesn't queue up — only the latest matters.
        stateJob?.cancel()
        stateJob = scope.launch {
            controller.sensorState.collectLatest { state ->
                updateNotification(state)
            }
        }
    }

    private fun handleStop() {
        Log.i(TAG, "Stop requested")
        val app = applicationContext as AnimoApp
        app.bleController.disconnect()
        stateJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startForegroundWith(notification: Notification) {
        startForeground(
            AnimoApp.SESSION_NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
        )
    }

    private fun updateNotification(state: SensorState) {
        val title = "Animo · active shift"
        val body = when {
            !state.isConnected -> "Sensor disconnected"
            state.isWarmingUp || state.ppiSampleCount == 0 -> "Warming up…"
            else -> {
                val score = (100 - state.stressScore).coerceIn(0, 100)
                val band = when {
                    score >= 75 -> "bright"
                    score >= 55 -> "steady"
                    score >= 35 -> "dimming"
                    else -> "low"
                }
                "Ember $score · $band"
            }
        }
        val mgr = getSystemService(android.app.NotificationManager::class.java) ?: return
        mgr.notify(AnimoApp.SESSION_NOTIFICATION_ID, buildNotification(title, body))
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BleSessionService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, AnimoApp.SESSION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_animo_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stopIntent,
            )
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "onDestroy")
        scope.coroutineContext[Job]?.cancel()
    }
}
