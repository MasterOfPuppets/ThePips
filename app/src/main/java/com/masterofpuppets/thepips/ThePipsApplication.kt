package com.masterofpuppets.thepips

import android.app.Application
import android.util.Log
import com.masterofpuppets.thepips.domain.repository.AppPreferencesRepository
import com.masterofpuppets.thepips.domain.repository.PipRepository
import com.masterofpuppets.thepips.feature.background.PipAlarmScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ThePipsApplication : Application() {

    @Inject
    lateinit var appPreferencesRepository: AppPreferencesRepository

    @Inject
    lateinit var pipRepository: PipRepository

    @Inject
    lateinit var pipAlarmScheduler: PipAlarmScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        keepAlarmInSync()
    }

    /**
     * Re-arms the alarm whenever the process starts and whenever the master switch, a schedule
     * or a pip's active state changes. This self-heals a broken alarm chain (e.g. after an
     * app update or force-stop) as soon as the app runs again.
     */
    private fun keepAlarmInSync() {
        appScope.launch {
            combine(
                appPreferencesRepository.isGlobalPipsEnabled,
                pipRepository.getAllSchedules()
            ) { _, _ -> }
                .catch { Log.e(TAG, "Failed to observe pip state", it) }
                .collectLatest {
                    runCatching { pipAlarmScheduler.reschedule() }
                        .onFailure { Log.e(TAG, "Failed to reschedule", it) }
                }
        }
    }

    private companion object {
        const val TAG = "ThePipsApplication"
    }
}
