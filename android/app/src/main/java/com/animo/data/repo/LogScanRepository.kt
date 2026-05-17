package com.animo.data.repo

import android.content.Context
import com.animo.data.models.LogCategory
import com.animo.data.prefs.PrefKeys
import com.animo.data.prefs.flowJson
import com.animo.data.prefs.readJson
import com.animo.data.prefs.writeJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import java.util.Calendar

@Serializable
data class LogScanRecord(
    val tagUid: String,
    val categoryName: String,    // LogCategory.name; allows enum to evolve without breaking blobs
    val scannedAtMs: Long,
) {
    val category: LogCategory? get() = LogCategory.fromName(categoryName)
}

/**
 * NFC log scans + the persistent map of tag UID → category. Tag UIDs are
 * the unique 7-byte hardware IDs every NFC tag has — we read them as hex.
 *
 * `bindings` is the small map of which tag means what; `scans` is the
 * append-only history of every tap.
 */
class LogScanRepository(private val context: Context) {

    /** Map<tagUid, LogCategory.name>. Empty until the user binds the first tag. */
    val bindings: Flow<Map<String, String>> =
        context.flowJson<Map<String, String>>(PrefKeys.TAG_BINDINGS)
            .map { it ?: emptyMap() }

    val recentScans: Flow<List<LogScanRecord>> =
        context.flowJson<List<LogScanRecord>>(PrefKeys.LOG_SCANS)
            .map { it ?: emptyList() }

    /** Counts of today's scans, keyed by category. Includes zero counts for absent categories. */
    val todayCounts: Flow<Map<LogCategory, Int>> = recentScans.map { all ->
        val cutoff = startOfTodayMs()
        val todayScans = all.filter { it.scannedAtMs >= cutoff }
        val map = LogCategory.all.associateWith { 0 }.toMutableMap()
        for (scan in todayScans) {
            val cat = scan.category ?: continue
            map[cat] = (map[cat] ?: 0) + 1
        }
        map
    }

    suspend fun categoryFor(tagUid: String): LogCategory? {
        val map = context.readJson<Map<String, String>>(PrefKeys.TAG_BINDINGS) ?: return null
        return LogCategory.fromName(map[tagUid])
    }

    suspend fun bind(tagUid: String, category: LogCategory) {
        val current = context.readJson<Map<String, String>>(PrefKeys.TAG_BINDINGS) ?: emptyMap()
        val next = current.toMutableMap().apply { put(tagUid, category.name) }
        context.writeJson(PrefKeys.TAG_BINDINGS, next.toMap())
    }

    suspend fun recordScan(tagUid: String, category: LogCategory) {
        val all = context.readJson<List<LogScanRecord>>(PrefKeys.LOG_SCANS) ?: emptyList()
        val next = all + LogScanRecord(tagUid, category.name, System.currentTimeMillis())
        // Cap at 1000 so the JSON blob stays small even after a lot of scanning.
        context.writeJson(PrefKeys.LOG_SCANS, next.takeLast(1000))
    }

    private fun startOfTodayMs(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
