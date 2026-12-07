package com.masterofpuppets.thepips.domain.audio

import com.masterofpuppets.thepips.domain.model.Pip

interface PipAudioPlayer {
    /**
     * Synthesizes and plays the audio for the given Pip (fire and forget).
     */
    fun playPip(pip: Pip)

    /**
     * Synthesizes and plays the audio for the given Pip, suspending until playback ends.
     */
    suspend fun playPipAndAwait(pip: Pip)

    /**
     * Stops any ongoing playback and releases resources if necessary.
     */
    fun stop()
}
