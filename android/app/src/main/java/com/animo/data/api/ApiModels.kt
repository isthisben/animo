package com.animo.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire models for the Animo backend.
 *
 * Serialised with kotlinx.serialization — already on the project (used by the
 * DataStore repos), so the API client adds no Moshi/Gson/KSP. The backend
 * speaks snake_case; @SerialName maps the snake_case JSON keys to camelCase
 * Kotlin properties.
 */

@Serializable
data class CreateSessionRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("shift_id") val shiftId: String,
    @SerialName("device_id") val deviceId: String? = null,
)

@Serializable
data class SessionResponse(
    @SerialName("session_id") val sessionId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("shift_id") val shiftId: String,
    @SerialName("device_id") val deviceId: String? = null,
    @SerialName("started_at") val startedAt: String,
)

/** One computed HRV/stress window — the unit uploaded to the backend. */
@Serializable
data class MetricSample(
    /** ISO-8601 UTC instant, e.g. Instant.now().toString(). */
    val timestamp: String,
    val rmssd: Double,
    val sdnn: Double,
    @SerialName("heart_rate") val heartRate: Int,
    @SerialName("stress_score") val stressScore: Int,
    @SerialName("signal_quality") val signalQuality: Double,
)

@Serializable
data class MetricsBatch(
    val samples: List<MetricSample>,
)

@Serializable
data class MetricsAccepted(
    @SerialName("session_id") val sessionId: String,
    val accepted: Int,
)

@Serializable
data class JoinShiftRequest(
    @SerialName("user_id") val userId: String,
    val name: String? = null,
)

@Serializable
data class JoinShiftResponse(
    @SerialName("shift_id") val shiftId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("joined_at") val joinedAt: String,
    @SerialName("shift_active") val shiftActive: Boolean,
)
