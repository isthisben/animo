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
data class MoodRecord(
    val rating: Int,        // 1–5
    val note: String,
    val loggedAtMs: Long,
)

/**
 * Mood log persistence. JSON list in DataStore — fine up to a few hundred
 * entries. Bigger than that and we move to Room.
 */
class MoodRepository(private val context: Context) {

    val recent: Flow<List<MoodRecord>> =
        context.flowJson<List<MoodRecord>>(PrefKeys.MOOD_ENTRIES)
            .map { it ?: emptyList() }

    suspend fun add(rating: Int, note: String) {
        val current = context.readJson<List<MoodRecord>>(PrefKeys.MOOD_ENTRIES) ?: emptyList()
        val next = current + MoodRecord(rating, note.trim(), System.currentTimeMillis())
        // Keep last 200 only — UI never shows more than ~30 anyway.
        context.writeJson(PrefKeys.MOOD_ENTRIES, next.takeLast(200))
    }
}
