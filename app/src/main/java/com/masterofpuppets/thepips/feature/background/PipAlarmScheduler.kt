package com.masterofpuppets.thepips.feature.background

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.masterofpuppets.thepips.MainActivity
import com.masterofpuppets.thepips.core.util.ExactAlarmPermission
import com.masterofpuppets.thepips.domain.repository.AppPreferencesRepository
import com.masterofpuppets.thepips.domain.repository.PipRepository
import com.masterofpuppets.thepips.domain.scheduling.NextPipCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps exactly one alarm armed: the next minute at which an active pip must play.
 *
 * [reschedule] is idempotent and derives everything from persisted state, so it is safe to
 * call from anywhere (app start, boot, app update, time change, settings change, after a pip).
 */
@Singleton
class PipAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pipRepository: PipRepository,
    private val appPreferencesRepository: AppPreferencesRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val mutex = Mutex()

    suspend fun reschedule(): Unit = mutex.withLock {
        if (!appPreferencesRepository.isGlobalPipsEnabled.first()) {
            clearAlarm()
            return@withLock
        }
        if (!ExactAlarmPermission.canScheduleExactAlarms(context)) {
            Log.w(TAG, "Pips enabled but exact alarm permission is missing; nothing scheduled")
            clearAlarm()
            return@withLock
        }

        val schedules = pipRepository.getAllSchedules().first()
        val next = NextPipCalculator.nextOccurrence(LocalDateTime.now(), schedules)
        if (next == null) {
            Log.i(TAG, "No active schedule; alarm cancelled")
            clearAlarm()
            return@withLock
        }

        val triggerAtMs = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            // setAlarmClock is exempt from Doze and App Standby restrictions, so the pip
            // fires on time even with the screen off for hours.
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMs, showAppPendingIntent()),
                firePendingIntent(triggerAtMs)
            )
            appPreferencesRepository.setNextPipAt(triggerAtMs)
            Log.i(TAG, "Next pip scheduled for $next")
        } catch (e: SecurityException) {
            Log.e(TAG, "Unable to schedule exact alarm", e)
            clearAlarm()
        }
    }

    suspend fun cancelAlarm(): Unit = mutex.withLock { clearAlarm() }

    private suspend fun clearAlarm() {
        alarmManager.cancel(firePendingIntent(triggerAtMs = 0L))
        appPreferencesRepository.setNextPipAt(null)
    }

    private fun firePendingIntent(triggerAtMs: Long): PendingIntent {
        val intent = Intent(context, PipAlarmReceiver::class.java).apply {
            action = PipAlarmReceiver.ACTION_FIRED
            putExtra(PipAlarmReceiver.EXTRA_TRIGGER_AT_MS, triggerAtMs)
        }
        // Extras do not take part in PendingIntent identity, so cancel() matches any trigger time.
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_FIRE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun showAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private companion object {
        const val TAG = "PipAlarmScheduler"
        const val REQUEST_CODE_FIRE = 0
        const val REQUEST_CODE_SHOW = 1
    }
}
