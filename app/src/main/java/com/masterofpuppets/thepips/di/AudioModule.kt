package com.masterofpuppets.thepips.di

import com.masterofpuppets.thepips.data.audio.AudioTrackPipPlayer
import com.masterofpuppets.thepips.domain.audio.PipAudioPlayer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioModule {

    @Binds
    @Singleton
    abstract fun bindPipAudioPlayer(
        audioTrackPipPlayer: AudioTrackPipPlayer
    ): PipAudioPlayer
}