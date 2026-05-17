package com.animo.data.models

data class SensorState(
    val isConnected: Boolean = false,
    val isStreaming: Boolean = false,
    val isWarmingUp: Boolean = false,
    val deviceId: String? = null,
    val batteryLevel: Int? = null,
    val currentHr: Int = 0,
    val rmssd: Double = 0.0,
    val sdnn: Double = 0.0,
    val stressScore: Int = 0,
    val stressLabel: String = "---",
    val ppiSampleCount: Int = 0,
    /** RMSSD slope in ms / minute. Positive = recovering, negative = climbing. */
    val recoverySlope: Double = 0.0,
    /** Breaths per minute, derived from RSA. 0 if not enough data. */
    val respirationRate: Double = 0.0,
    /** 0.0–1.0 fraction of last 30s samples that weren't motion-blocked. */
    val signalQuality: Double = 0.0,
)
