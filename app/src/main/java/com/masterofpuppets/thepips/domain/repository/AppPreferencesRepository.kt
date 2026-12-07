package com.masterofpuppets.thepips.domain.repository

import kotlinx.coroutines.flow.Flow

interface AppPreferencesRepository {
    val isGlobalPipsEnabled: Flow<Boolean>
    suspend fun setGlobalPipsEnabled(enabled: Boolean)

    /** Epoch millis of the currently armed alarm, or null when nothing is scheduled. */
    val nextPipAtMs: Flow<Long?>
    suspend fun setNextPipAt(epochMs: Long?)

    /** Epoch millis of the last scheduled pip that actually played, or null if none yet. */
    val lastPipAtMs: Flow<Long?>
    suspend fun setLastPipAt(epochMs: Long)
}
