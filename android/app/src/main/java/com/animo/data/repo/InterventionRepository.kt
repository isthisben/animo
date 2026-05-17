package com.animo.data.repo

import android.content.Context
import com.animo.data.prefs.PrefKeys
import com.animo.data.prefs.flowJson
import com.animo.data.prefs.readJson
import com.animo.data.prefs.writeJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
data class InterventionRecord(
    val interventionId: String,
    val title: String,                     // denormalized — id alone forces a join the UI shouldn't need
    val startedAtMs: Long,
    val completedAtMs: Long,
    val rmssdBefore: Double? = null,
    val rmssdAfter: Double? = null,
    val hrBefore: Int? = null,
    val hrAfter: Int? = null,
    val completed: Boolean = true,
)

/**
 * Records of completed (or ended-early) intervention sessions, with HRV
 * deltas when the sensor was connected for the duration.
 */
class InterventionRepository(private val context: Context) {

    val recent: Flow<List<InterventionRecord>> =
        context.flowJson<List<InterventionRecord>>(PrefKeys.INTERVENTION_LOGS)
            .map { it ?: emptyList() }

    suspend fun log(record: InterventionRecord) {
        val current = context.readJson<List<InterventionRecord>>(PrefKeys.INTERVENTION_LOGS) ?: emptyList()
        context.writeJson(PrefKeys.INTERVENTION_LOGS, (current + record).takeLast(500))
    }
}
