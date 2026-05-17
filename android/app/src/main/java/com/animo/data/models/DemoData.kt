package com.animo.data.models

/**
 * Pre-built sensor state for screenshots, demos, and stakeholder reviews.
 * Renders every screen in a polished "calm shift, recovered nurse" state:
 * stress 9 → ember 91, HR 64 bpm, RMSSD 58 ms, paced breathing, clean signal.
 *
 * Use via the demo entry on ConnectScreen — never via the live BLE pipeline.
 */
fun demoSensorState(): SensorState = SensorState(
    isConnected = true,
    isStreaming = true,
    isWarmingUp = false,
    deviceId = "B12C9F4A",
    batteryLevel = 87,
    currentHr = 64,
    rmssd = 58.0,
    sdnn = 72.0,
    stressScore = 9,
    stressLabel = "relaxed",
    ppiSampleCount = 1247,
    recoverySlope = 1.2,
    respirationRate = 6.0,
    signalQuality = 0.94,
)
