package com.animo.data.repo

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.animo.data.prefs.PrefKeys
import com.animo.data.prefs.animoDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The user's name + first-launch flags. No real auth — just enough for
 * "Welcome back, Sarah." and to know when to show the intro carousel.
 */
class NameRepository(private val context: Context) {

    val userName: Flow<String?> = context.animoDataStore.data.map { it[PrefKeys.USER_NAME] }

    val introSeen: Flow<Boolean> = context.animoDataStore.data.map { it[PrefKeys.INTRO_SEEN] ?: false }

    suspend fun setName(name: String) {
        context.animoDataStore.edit { it[PrefKeys.USER_NAME] = name.trim() }
    }

    suspend fun markIntroSeen() {
        context.animoDataStore.edit { it[PrefKeys.INTRO_SEEN] = true }
    }
}
