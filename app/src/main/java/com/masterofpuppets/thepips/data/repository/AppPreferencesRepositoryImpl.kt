package com.masterofpuppets.thepips.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.masterofpuppets.thepips.domain.repository.AppPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AppPreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : AppPreferencesRepository {

    private companion object {
        val GLOBAL_PIPS_ENABLED_KEY = booleanPreferencesKey("global_pips_enabled")
        val NEXT_PIP_AT_KEY = longPreferencesKey("next_pip_at_ms")
        val LAST_PIP_AT_KEY = longPreferencesKey("last_pip_at_ms")
    }

    // distinctUntilChanged: writes to the other keys must not re-emit this value (which would
    // otherwise re-trigger rescheduling in an endless loop).
    override val isGlobalPipsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[GLOBAL_PIPS_ENABLED_KEY] ?: false // Default state is disabled
    }.distinctUntilChanged()

    override suspend fun setGlobalPipsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[GLOBAL_PIPS_ENABLED_KEY] = enabled
        }
    }

    override val nextPipAtMs: Flow<Long?> =
        dataStore.data.map { it[NEXT_PIP_AT_KEY] }.distinctUntilChanged()

    override suspend fun setNextPipAt(epochMs: Long?) {
        dataStore.edit { preferences ->
            if (epochMs == null) {
                preferences.remove(NEXT_PIP_AT_KEY)
            } else {
                preferences[NEXT_PIP_AT_KEY] = epochMs
            }
        }
    }

    override val lastPipAtMs: Flow<Long?> =
        dataStore.data.map { it[LAST_PIP_AT_KEY] }.distinctUntilChanged()

    override suspend fun setLastPipAt(epochMs: Long) {
        dataStore.edit { preferences ->
            preferences[LAST_PIP_AT_KEY] = epochMs
        }
    }
}
