package com.animo.data.api

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Retrofit interface for the Animo backend — upload slice only.
 *
 * The app keeps computing HRV on-device (the BLE/HRV pipeline is untouched);
 * these endpoints just ship the already-computed windows upstream so the
 * backend can build an aggregate shift fire. The app never downloads other
 * nurses' data — its own UI stays driven by the local SensorState.
 */
interface AnimoApi {

    /** Record this nurse as a member of the shift. Best-effort, idempotent. */
    @POST("api/shifts/{shiftId}/join")
    suspend fun joinShift(
        @Path("shiftId") shiftId: String,
        @Body body: JoinShiftRequest,
    ): JoinShiftResponse

    /** Start a monitoring session (called when the Polar sensor connects). */
    @POST("api/sessions")
    suspend fun createSession(@Body body: CreateSessionRequest): SessionResponse

    /** Upload a batch of computed HRV/stress windows for an open session. */
    @POST("api/sessions/{sessionId}/metrics")
    suspend fun uploadMetrics(
        @Path("sessionId") sessionId: String,
        @Body body: MetricsBatch,
    ): MetricsAccepted
}
