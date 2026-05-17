package com.animo

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.animo.ble.BleController
import com.animo.data.api.MetricsUploader
import com.animo.data.repo.InterventionRepository
import com.animo.data.repo.LogScanRepository
import com.animo.data.repo.MoodRepository
import com.animo.data.repo.NameRepository

/**
 * App-scoped singletons so every screen reads/writes through the same
 * DataStore-backed repos. No DI framework yet — at this size the lazy
 * properties below are enough.
 *
 * BleController is also Application-scoped so the BLE pipeline survives
 * Activity death — required for the foreground service to keep streaming
 * with the screen off.
 */
class AnimoApp : Application() {

    companion object {
        /** Channel id for the persistent foreground-service notification. */
        const val SESSION_CHANNEL_ID = "animo_session"
        /** Single id reused for the foreground notification — only one runs. */
        const val SESSION_NOTIFICATION_ID = 1001
    }

    val nameRepo by lazy { NameRepository(this) }
    val moodRepo by lazy { MoodRepository(this) }
    val interventionRepo by lazy { InterventionRepository(this) }
    val logScanRepo by lazy { LogScanRepository(this) }

    val bleController by lazy { BleController(this) }

    /**
     * Uploads computed HRV/stress windows to the backend. Application-scoped
     * so it keeps running across Activity death, like the BLE pipeline it
     * observes.
     */
    val metricsUploader by lazy { MetricsUploader(bleController) }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        // Observe the BLE pipeline for windows to upload. Idle and network-free
        // until a sensor actually connects.
        metricsUploader.start()
    }

    private fun ensureNotificationChannel() {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            SESSION_CHANNEL_ID,
            "Active shift",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shown while Animo is monitoring your shift. " +
                    "Required by Android to keep the sensor connected."
            setShowBadge(false)
            enableVibration(false)
            enableLights(false)
        }
        mgr.createNotificationChannel(channel)
    }
}
