package com.animo.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Single AnimoApp-scoped DataStore (preferences). Wraps the noisy DSL into
 * a small set of helpers that the repositories use. JSON-encoded list blobs
 * are good enough for the current data volumes — switch to Room when entries
 * outgrow it (multi-thousand rows / cross-table queries).
 */
val Context.animoDataStore by preferencesDataStore(name = "animo_prefs")

object PrefKeys {
    val USER_NAME = stringPreferencesKey("user_name")
    val INTRO_SEEN = booleanPreferencesKey("intro_seen")
    /** JSON: Map<String tagUid, String LogCategory.name> */
    val TAG_BINDINGS = stringPreferencesKey("tag_bindings_v1")
    /** JSON: List<LogScanRecord> */
    val LOG_SCANS = stringPreferencesKey("log_scans_v1")
    /** JSON: List<MoodRecord> */
    val MOOD_ENTRIES = stringPreferencesKey("mood_entries_v1")
    /** JSON: List<InterventionRecord> */
    val INTERVENTION_LOGS = stringPreferencesKey("intervention_logs_v1")
}

/** Lenient + ignore-unknown so old blobs keep loading after schema additions. */
val animoJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

/**
 * Read a string-encoded JSON blob and decode it. Returns null on missing/corrupt.
 */
suspend inline fun <reified T> Context.readJson(key: Preferences.Key<String>): T? {
    val raw = animoDataStore.data.first()[key] ?: return null
    return runCatching { animoJson.decodeFromString<T>(raw) }.getOrNull()
}

/**
 * Encode a value as JSON and write to DataStore.
 */
suspend inline fun <reified T> Context.writeJson(key: Preferences.Key<String>, value: T) {
    val raw = animoJson.encodeToString(value)
    animoDataStore.edit { it[key] = raw }
}

/**
 * Flow of decoded JSON values. Emits null when key missing or decode fails.
 */
inline fun <reified T> Context.flowJson(key: Preferences.Key<String>): Flow<T?> =
    animoDataStore.data.map { prefs ->
        prefs[key]?.let { raw -> runCatching { animoJson.decodeFromString<T>(raw) }.getOrNull() }
    }
