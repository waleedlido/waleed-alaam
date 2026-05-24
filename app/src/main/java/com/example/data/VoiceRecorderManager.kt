package com.example.data

import android.content.Context
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.io.IOException

class VoiceRecorderManager(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTime: Long = 0L
    private var totalElapsedMs: Long = 0L
    private var isRecording = false
    private var isPaused = false
    private var isBluetoothScoActive = false

    fun getRecordingState(): Boolean = isRecording
    fun getPausedState(): Boolean = isPaused

    suspend fun startRecording(quality: String, sourceName: String): Boolean {
        if (isRecording) return false

        // Start Bluetooth SCO if selected source is Bluetooth to enable wireless high sensitivity headset microphone
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (sourceName == "Bluetooth Audio" || sourceName == "Bluetooth") {
            try {
                audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
                audioManager?.startBluetoothSco()
                audioManager?.isBluetoothScoOn = true
                isBluetoothScoActive = true
                Log.d("VoiceRecorderManager", "Bluetooth SCO started and audio mode set to COMMUNICATION for high quality.")
                
                // Wait for SCO to connect (up to 2 seconds) to avoid weak sound routed to phone mic
                var retry = 0
                while (audioManager?.isBluetoothScoOn == false && retry < 20) {
                    kotlinx.coroutines.delay(100)
                    retry++
                }
                Log.d("VoiceRecorderManager", "Bluetooth SCO connection wait completed. SCO On: ${audioManager?.isBluetoothScoOn}")
            } catch (e: Exception) {
                Log.e("VoiceRecorderManager", "Failed to start Bluetooth SCO for voice recording", e)
            }
        } else if (sourceName == "Speaker") {
            Log.d("VoiceRecorderManager", "Speaker source selected. Capturing audio via CAMCORDER high-gain mic suited for speakerphone recordings.")
        }

        val format = when (quality) {
            "High" -> MediaRecorder.OutputFormat.MPEG_4
            "Lossless" -> MediaRecorder.OutputFormat.THREE_GPP
            else -> MediaRecorder.OutputFormat.MPEG_4
        }
        val extension = when (quality) {
            "Lossless" -> "3gp"
            else -> "m4a"
        }

        val filename = "Recording_${System.currentTimeMillis()}.$extension"
        currentFile = File(context.filesDir, filename)

        // Map UI sources to real AudioSources safely
        val primaryAudioSource = when (sourceName) {
            "Bluetooth Audio", "Bluetooth" -> MediaRecorder.AudioSource.VOICE_COMMUNICATION
            "Speaker" -> MediaRecorder.AudioSource.CAMCORDER
            "System Call Audio", "System Audio" -> MediaRecorder.AudioSource.VOICE_CALL
            else -> MediaRecorder.AudioSource.MIC
        }

        // Build list of candidate audio sources to try sequentially if the primary one fails (due to active VoIP mic blocking)
        val audioSourcesToTry = mutableListOf<Int>()
        audioSourcesToTry.add(primaryAudioSource)
        
        // Add robust sequential fallbacks
        val fallbacks = listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, // Has high concurrent availability on Android
            MediaRecorder.AudioSource.CAMCORDER,         // Often bypasses standard telecom and VoIP blocks entirely
            MediaRecorder.AudioSource.MIC,               // Standard mic
            MediaRecorder.AudioSource.VOICE_COMMUNICATION
        )
        for (f in fallbacks) {
            if (!audioSourcesToTry.contains(f)) {
                audioSourcesToTry.add(f)
            }
        }

        var successfullyStarted = false
        var activeSourceUsed = -1

        for (source in audioSourcesToTry) {
            Log.d("VoiceRecorderManager", "Attempting AudioSource: $source")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            try {
                recorder.setAudioSource(source)
                recorder.setOutputFormat(format)
                recorder.setOutputFile(currentFile!!.absolutePath)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)

                when (quality) {
                    "High" -> {
                        recorder.setAudioSamplingRate(44100)
                        recorder.setAudioEncodingBitRate(192000)
                    }
                    "Lossless" -> {
                        recorder.setAudioSamplingRate(48000)
                        recorder.setAudioEncodingBitRate(320000)
                    }
                    "Low" -> {
                        recorder.setAudioSamplingRate(16000)
                        recorder.setAudioEncodingBitRate(64000)
                    }
                    else -> { // Standard
                        recorder.setAudioSamplingRate(32000)
                        recorder.setAudioEncodingBitRate(128000)
                    }
                }

                recorder.prepare()
                recorder.start()

                // If start() runs without throwing, we successfully acquired a working stream!
                mediaRecorder = recorder
                successfullyStarted = true
                activeSourceUsed = source
                Log.d("VoiceRecorderManager", "Successfully started call recorder using AudioSource code: $source")
                break
            } catch (e: Exception) {
                Log.w("VoiceRecorderManager", "Failed starting recorder with source: $source. Trying next fallback candidate.", e)
                try {
                    recorder.reset()
                } catch (_: Exception) {}
                recorder.release()
            }
        }

        if (successfullyStarted) {
            isRecording = true
            isPaused = false
            startTime = System.currentTimeMillis()
            totalElapsedMs = 0L
            Log.d("VoiceRecorderManager", "Recording is officially active. Saving to: ${currentFile!!.absolutePath}")
            return true
        } else {
            Log.e("VoiceRecorderManager", "All attempted AudioSource candidate fallbacks failed! Concurrent mic access blocks couldn't be resolved.")
            releaseRecorder()
            return false
        }
    }

    fun pauseRecording(): Boolean {
        if (!isRecording || isPaused) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                mediaRecorder?.pause()
                isPaused = true
                totalElapsedMs += System.currentTimeMillis() - startTime
                Log.d("VoiceRecorderManager", "Recording paused")
                return true
            } catch (e: Exception) {
                Log.e("VoiceRecorderManager", "Pause failed", e)
            }
        }
        return false
    }

    fun resumeRecording(): Boolean {
        if (!isRecording || !isPaused) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                mediaRecorder?.resume()
                isPaused = false
                startTime = System.currentTimeMillis()
                Log.d("VoiceRecorderManager", "Recording resumed")
                return true
            } catch (e: Exception) {
                Log.e("VoiceRecorderManager", "Resume failed", e)
            }
        }
        return false
    }

    fun stopRecording(): RecordingResult? {
        if (!isRecording) return null
        try {
            mediaRecorder?.stop()
            if (!isPaused) {
                totalElapsedMs += System.currentTimeMillis() - startTime
            }
        } catch (e: Exception) {
            Log.e("VoiceRecorderManager", "Stop failed", e)
            // Recording might be too short, delete if empty
            currentFile?.delete()
            releaseRecorder()
            return null
        }

        val file = currentFile
        val durationSec = totalElapsedMs / 1000L
        val size = file?.length() ?: 0L

        isRecording = false
        isPaused = false
        releaseRecorder()

        if (file != null && file.exists() && size > 100) {
            return RecordingResult(file.absolutePath, durationSec, size)
        }
        return null
    }

    fun maxAmplitude(): Int {
        if (!isRecording || isPaused) return 0
        return try {
            mediaRecorder?.maxAmplitude ?: 0
        } catch (e: Exception) {
            0
        }
    }

    fun cancelRecording() {
        if (!isRecording) return
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {}
        currentFile?.delete()
        isRecording = false
        isPaused = false
        releaseRecorder()
    }

    private fun releaseRecorder() {
        mediaRecorder?.release()
        mediaRecorder = null
        if (isBluetoothScoActive) {
            try {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audioManager?.stopBluetoothSco()
                audioManager?.isBluetoothScoOn = false
                audioManager?.mode = AudioManager.MODE_NORMAL
                isBluetoothScoActive = false
                Log.d("VoiceRecorderManager", "Bluetooth SCO stopped and audio mode reset to NORMAL on release.")
            } catch (e: Exception) {
                Log.e("VoiceRecorderManager", "Failed to stop Bluetooth SCO", e)
            }
        }
    }

    data class RecordingResult(
        val filePath: String,
        val durationSeconds: Long,
        val sizeBytes: Long
    )
}
