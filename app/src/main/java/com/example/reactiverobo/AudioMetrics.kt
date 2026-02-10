package com.example.reactiverobo

data class AudioMetrics(
    val amplitude: Float = 0f, // Normalized 0.0 to 1.0
    val soundType: SoundType = SoundType.SILENCE,
    val isSurprised: Boolean = false,
    val isListening: Boolean = false,
    val isUserPresent: Boolean = false,
    val emotion: RoboEmotion = RoboEmotion.NEUTRAL
)

enum class SoundType {
    SILENCE,
    NORMAL_SPEECH,
    LOUD_SOUND,
    LISTENING
}

enum class RoboEmotion {
    NEUTRAL,
    SLEEP,
    SAD,
    SURPRISED,
    LISTENING
}
