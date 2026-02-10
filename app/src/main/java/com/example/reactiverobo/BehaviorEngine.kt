package com.example.reactiverobo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BehaviorEngine {
    private val _combinedMetrics = MutableStateFlow(AudioMetrics())
    val combinedMetrics = _combinedMetrics.asStateFlow()

    private var lastUserVisibleTime: Long = System.currentTimeMillis()
    private val presenceHoldDuration = 1500L // 1.5s grace period for face tracking
    private var noUserStartTime: Long = 0
    private val sleepDelay = 5000L // 5 seconds for sleep

    fun update(audio: AudioMetrics, isUserPresent: Boolean) {
        val currentTime = System.currentTimeMillis()
        
        if (isUserPresent) {
            lastUserVisibleTime = currentTime
        }
        
        val effectivelyPresent = (currentTime - lastUserVisibleTime) < presenceHoldDuration

        val finalEmotion = when {
            !effectivelyPresent -> {
                if (noUserStartTime == 0L) noUserStartTime = currentTime
                if (currentTime - noUserStartTime > sleepDelay) RoboEmotion.SLEEP else RoboEmotion.SAD
            }
            else -> {
                noUserStartTime = 0
                when {
                    audio.isSurprised -> RoboEmotion.SURPRISED
                    audio.isListening -> RoboEmotion.LISTENING
                    else -> RoboEmotion.NEUTRAL
                }
            }
        }

        // If no user, ignore audio amplitude (robo is asleep/sad)
        val finalAmplitude = if (effectivelyPresent) audio.amplitude else 0f

        _combinedMetrics.value = audio.copy(
            amplitude = finalAmplitude,
            isUserPresent = effectivelyPresent,
            emotion = finalEmotion
        )
    }
}
