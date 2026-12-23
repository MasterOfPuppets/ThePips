package com.masterofpuppets.thepips.feature.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.masterofpuppets.thepips.domain.audio.PipAudioPlayer
import com.masterofpuppets.thepips.domain.repository.AppPreferencesRepository
import com.masterofpuppets.thepips.domain.repository.PipRepository
import com.masterofpuppets.thepips.domain.scheduling.NextPipCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class PipAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var pipRepository: PipRepository

    @Inject
    lateinit var appPreferencesRepository: AppPreferencesRepository

    @Inject
    lateinit var pipAudioPlayer: PipAudioPlayer

    @Inject
    lateinit var pipAlarmScheduler: PipAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != ACTION_FIRED && action !in RESCHEDULE_ACTIONS) return

        val pendingResult = goAsync()
        val handler = CoroutineExceptionHandler { _, e -> Log.e(TAG, "Unhandled error", e) }
        CoroutineScope(SupervisorJob() + Dispatchers.IO + handler).launch {
            try {
                if (action == ACTION_FIRED) {
                    runCatching { playDuePip(intent) }
                        .onFailure { Log.e(TAG, "Failed to play pip", it) }
                }
            } finally {
                // Always re-arm, whatever happened above: a broken chain means silence forever.
                runCatching { pipAlarmScheduler.reschedule() }
                    .onFailure { Log.e(TAG, "Failed to reschedule", it) }
                pendingResult.finish()
            }
        }
    }

    private suspend fun playDuePip(intent: Intent) {
        if (!appPreferencesRepository.isGlobalPipsEnabled.first()) return

        val nowMs = System.currentTimeMillis()
        val triggerAtMs = intent.getLongExtra(EXTRA_TRIGGER_AT_MS, 0L).takeIf { it > 0 } ?: nowMs
        if (nowMs - triggerAtMs > MAX_LATENESS_MS) {
            Log.w(TAG, "Alarm delivered ${(nowMs - triggerAtMs) / 1000}s late; skipping stale pip")
            return
        }

        // Match against the minute the alarm was meant for, not the delivery time.
        val scheduledAt = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(triggerAtMs),
            ZoneId.systemDefault()
        )
        val match = NextPipCalculator.findMatch(scheduledAt, pipRepository.getAllSchedules().first())
            ?: return

        // Wait for playback to finish before finish(): once the broadcast completes the process
        // may be frozen or killed, cutting the sound.
        withTimeoutOrNull(PLAYBACK_TIMEOUT_MS) { pipAudioPlayer.playAlarmAndAwait(match.pip) }
        appPreferencesRepository.setLastPipAt(triggerAtMs)
    }

    companion object {
        private const val TAG = "PipAlarmReceiver"

        const val ACTION_FIRED = "com.masterofpuppets.thepips.ACTION_PIP_FIRED"
        const val EXTRA_TRIGGER_AT_MS = "com.masterofpuppets.thepips.EXTRA_TRIGGER_AT_MS"

        private const val MAX_LATENESS_MS = 2 * 60 * 1000L
        private const val PLAYBACK_TIMEOUT_MS = 8_000L

        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            // AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED (API 31+)
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
    }
}
