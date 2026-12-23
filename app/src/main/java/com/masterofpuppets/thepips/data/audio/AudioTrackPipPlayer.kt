package com.masterofpuppets.thepips.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.masterofpuppets.thepips.domain.audio.PipAudioPlayer
import com.masterofpuppets.thepips.domain.model.Pip
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AudioTrackPipPlayer @Inject constructor(
    @ApplicationContext context: Context
) : PipAudioPlayer {

    private val sampleRate = PipSynthesizer.DEFAULT_SAMPLE_RATE
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val lock = Any()
    private var playJob: Job? = null
    private var isAlarmPlaying: Boolean = false

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default +
            CoroutineExceptionHandler { _, e -> Log.e(TAG, "Pip playback failed", e) }
    )

    override fun playPreview(pip: Pip) {
        synchronized(lock) {
            // Never let a UI preview interrupt an active scheduled time signal.
            if (isAlarmPlaying && playJob?.isActive == true) return
            startPlaybackLocked(pip = pip, isAlarm = false)
        }
    }

    override fun stopPreview() {
        synchronized(lock) {
            if (!isAlarmPlaying) {
                playJob?.cancel()
                playJob = null
            }
        }
    }

    override suspend fun playAlarmAndAwait(pip: Pip) {
        val job = synchronized(lock) {
            startPlaybackLocked(pip = pip, isAlarm = true)
        }
        job.join()
    }

    override fun stop() {
        synchronized(lock) {
            playJob?.cancel()
            playJob = null
            isAlarmPlaying = false
        }
    }

    private fun startPlaybackLocked(pip: Pip, isAlarm: Boolean): Job {
        playJob?.cancel()
        isAlarmPlaying = isAlarm

        lateinit var launchedJob: Job
        launchedJob = scope.launch {
            val audioBuffer = PipSynthesizer.synthesize(pip, sampleRate) ?: return@launch
            val attributes = buildAudioAttributes(isAlarm = isAlarm)
            val focusRequest = buildFocusRequest(attributes)
            audioManager?.requestAudioFocus(focusRequest)

            val track = buildTrack(audioBuffer, attributes)
            try {
                val written = track.write(audioBuffer, 0, audioBuffer.size)
                if (written > 0) {
                    track.play()
                    delay(audioBuffer.size * 1000L / sampleRate)
                }
            } finally {
                withContext(NonCancellable) {
                    runCatching {
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                    }
                    track.release()
                    audioManager?.abandonAudioFocusRequest(focusRequest)
                    synchronized(lock) {
                        if (playJob === launchedJob) {
                            playJob = null
                            isAlarmPlaying = false
                        }
                    }
                }
            }
        }
        playJob = launchedJob
        return launchedJob
    }

    private fun buildAudioAttributes(isAlarm: Boolean): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(
                if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun buildFocusRequest(attributes: AudioAttributes): AudioFocusRequest =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { }
            .build()

    private fun buildTrack(audioBuffer: ShortArray, attributes: AudioAttributes): AudioTrack =
        AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(audioBuffer.size * 2) // 16-bit PCM = 2 bytes per sample
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

    private companion object {
        const val TAG = "AudioTrackPipPlayer"
    }
}
