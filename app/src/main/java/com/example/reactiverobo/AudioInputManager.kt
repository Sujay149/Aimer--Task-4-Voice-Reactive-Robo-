package com.example.reactiverobo

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class AudioInputManager {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var recordingJob: Job? = null

    private val _audioMetrics = MutableStateFlow(AudioMetrics())
    val audioMetrics = _audioMetrics.asStateFlow()

    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

    private val lowThreshold = 0.02f
    private val highThreshold = 0.5f
    
    // Smoothing factor (exponential smoothing) - increased for snappier response
    private var smoothedAmplitude = 0f
    private val smoothingAlpha = 0.5f

    @SuppressLint("MissingPermission")
    fun startListening(scope: CoroutineScope) {
        if (isRecording) return
        
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            return
        }

        audioRecord?.startRecording()
        isRecording = true

        recordingJob = scope.launch(Dispatchers.IO) {
            val buffer = ShortArray(bufferSize)
            while (isRecording) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    processAudio(buffer, read)
                }
                delay(16) // ~60fps processing
            }
        }
    }

    // Listening detection
    private var listeningStartTime: Long = 0
    private val listeningThresholdDuration = 1000L // 1 second

    // Surprised detection
    private var surprisedUntil: Long = 0
    private val surprisedDuration = 1000L // 1 second hold

    private fun processAudio(buffer: ShortArray, read: Int) {
        var sum = 0.0
        for (i in 0 until read) {
            sum += buffer[i] * buffer[i]
        }
        val rms = sqrt(sum / read) / 32768.0 // Normalize to 0.0 - 1.0
        
        // Apply exponential smoothing
        val currentAmplitude = rms.toFloat().coerceIn(0f, 1f)
        smoothedAmplitude = smoothingAlpha * currentAmplitude + (1 - smoothingAlpha) * smoothedAmplitude

        val currentTime = System.currentTimeMillis()

        // Check for listening state (sustained low-to-mid level sound)
        if (currentAmplitude > lowThreshold && currentAmplitude < highThreshold) {
            if (listeningStartTime == 0L) {
                listeningStartTime = currentTime
            }
        } else {
            listeningStartTime = 0
        }

        val isListening = listeningStartTime != 0L && (currentTime - listeningStartTime) > listeningThresholdDuration

        // Update Surprised state with a 1-second hold
        if (currentAmplitude > highThreshold) {
            surprisedUntil = currentTime + surprisedDuration
        }
        
        val isSurprised = currentTime < surprisedUntil

        val type = when {
            isSurprised -> SoundType.LOUD_SOUND
            isListening -> SoundType.LISTENING
            smoothedAmplitude > lowThreshold -> SoundType.NORMAL_SPEECH
            else -> SoundType.SILENCE
        }

        _audioMetrics.value = AudioMetrics(
            amplitude = if (isSurprised) 1.0f else smoothedAmplitude,
            soundType = type,
            isSurprised = isSurprised,
            isListening = isListening
        )
    }

    fun stopListening() {
        isRecording = false
        recordingJob?.cancel()
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
    }
}
