package com.masterofpuppets.thepips.domain.audio

import com.masterofpuppets.thepips.domain.model.Pip

interface PipAudioPlayer {
    /**
     * Synthesizes and plays a UI preview on the media stream (fire and forget).
     */
    fun playPreview(pip: Pip)

    /**
     * Stops an ongoing UI preview without interrupting a scheduled alarm playback.
     */
    fun stopPreview()

    /**
     * Synthesizes and plays a scheduled alarm pip on the alarm stream, suspending until finished.
     */
    suspend fun playAlarmAndAwait(pip: Pip)

    /**
     * Stops any ongoing playback immediately.
     */
    fun stop()
}
