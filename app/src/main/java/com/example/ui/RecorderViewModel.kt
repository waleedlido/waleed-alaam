package com.example.ui

import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import android.media.MediaPlayer

class RecorderViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val db = AppDatabase.getDatabase(application)
    private val repository = RecordingRepository(db.recordingDao())
    private val voiceRecorderManager = VoiceRecorderManager(application)
    private val geminiService = GeminiService()

    // Recordings Flow
    val recordings: StateFlow<List<RecordingEntity>> = repository.allRecordings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteRecordings: StateFlow<List<RecordingEntity>> = repository.favoriteRecordings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Recorder UI state
    private val _isRecording = MutableStateFlow(false)
    val isRecording = _isRecording.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused = _isPaused.asStateFlow()

    private val _currentDuration = MutableStateFlow(0L)
    val currentDuration = _currentDuration.asStateFlow()

    private val _amplitudes = MutableStateFlow<List<Float>>(emptyList())
    val amplitudes = _amplitudes.asStateFlow()

    private val _selectedQuality = MutableStateFlow("Standard") // Low, Standard, High, Lossless
    val selectedQuality = _selectedQuality.asStateFlow()

    private val _selectedSource = MutableStateFlow("Microphone") // Microphone, Speaker, Bluetooth
    val selectedSource = _selectedSource.asStateFlow()

    // Active screen navigation state
    private val _currentTab = MutableStateFlow(0) // 0: Recorder, 1: Calls, 2: Recordings, 3: TTS/STT, 4: Settings
    val currentTab = _currentTab.asStateFlow()

    // Player State
    private var mediaPlayer: MediaPlayer? = null
    private val _playingId = MutableStateFlow<Long?>(null)
    val playingId = _playingId.asStateFlow()

    private val _playbackPosition = MutableStateFlow(0f) // 0.0 to 1.0 progress
    val playbackPosition = _playbackPosition.asStateFlow()

    private val _playbackTimeCurrent = MutableStateFlow(0L) // in seconds
    val playbackTimeCurrent = _playbackTimeCurrent.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f) // 1x, 1.5x, 2x
    val playbackSpeed = _playbackSpeed.asStateFlow()

    // Speech to text transcribing state
    private val _transcribingId = MutableStateFlow<Long?>(null)
    val transcribingId = _transcribingId.asStateFlow()

    // Text to Speech
    private var tts: TextToSpeech? = null
    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady = _isTtsReady.asStateFlow()

    private val _ttsLanguage = MutableStateFlow("ar") // "ar" or "en"
    val ttsLanguage = _ttsLanguage.asStateFlow()

    private val _ttsSpeaking = MutableStateFlow(false)
    val ttsSpeaking = _ttsSpeaking.asStateFlow()

    // PIN lock state
    private val _appPin = MutableStateFlow("") // set empty initially
    val appPin = _appPin.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked = _isLocked.asStateFlow()

    // Sound Wave timer job
    private var recorderJob: Job? = null
    private var playerTimerJob: Job? = null

    // Call VoIP Simulation
    private val _isVoipActive = MutableStateFlow(false)
    val isVoipActive = _isVoipActive.asStateFlow()

    private val _simulatedContactName = MutableStateFlow("محمد علي")
    val simulatedContactName = _simulatedContactName.asStateFlow()

    fun setSimulatedContactName(name: String) {
        _simulatedContactName.value = name
    }

    // VoIP and Call Tracking States
    private val _isAutoRecordCallChecked = MutableStateFlow(true)
    val isAutoRecordCallChecked = _isAutoRecordCallChecked.asStateFlow()

    private val _isVoipAutoChecked = MutableStateFlow(false)
    val isVoipAutoChecked = _isVoipAutoChecked.asStateFlow()

    private val _isBluetoothRerouteChecked = MutableStateFlow(true)
    val isBluetoothRerouteChecked = _isBluetoothRerouteChecked.asStateFlow()

    fun setAutoRecordCall(checked: Boolean) {
        _isAutoRecordCallChecked.value = checked
    }

    fun setVoipAuto(checked: Boolean) {
        _isVoipAutoChecked.value = checked
    }

    fun setBluetoothReroute(checked: Boolean) {
        _isBluetoothRerouteChecked.value = checked
    }

    init {
        // Initialize TTS
        tts = TextToSpeech(application, this)
        loadPin()
        CallRecordingCoordinator.registerViewModel(this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            _isTtsReady.value = true
            updateTtsLanguage()
        } else {
            Log.e("RecorderViewModel", "TTS initialization failed")
        }
    }

    fun setTtsLanguage(lang: String) {
        _ttsLanguage.value = lang
        updateTtsLanguage()
    }

    private fun updateTtsLanguage() {
        val locale = if (_ttsLanguage.value == "ar") Locale("ar") else Locale.ENGLISH
        tts?.language = locale
    }

    fun setTab(tabIndex: Int) {
        _currentTab.value = tabIndex
    }

    fun setQuality(quality: String) {
        _selectedQuality.value = quality
    }

    fun setSource(source: String) {
        _selectedSource.value = source
    }

    // --- Core Recording Handling ---

    fun startRecording(customTitle: String? = null, type: String = "VOICE", contactName: String? = null, forceSource: String? = null) {
        viewModelScope.launch {
            stopPlayback()
            val sourceToUse = forceSource ?: _selectedSource.value
            val started = voiceRecorderManager.startRecording(_selectedQuality.value, sourceToUse)
            if (started) {
                _isRecording.value = true
                _isPaused.value = false
                _currentDuration.value = 0L
                _amplitudes.value = emptyList()

                // Start timer & amplitude polling
                recorderJob = viewModelScope.launch {
                    val sampleHistory = mutableListOf<Float>()
                    var msCounter = 0
                    while (_isRecording.value) {
                        delay(100)
                        if (!_isPaused.value) {
                            msCounter += 100
                            if (msCounter >= 1000) {
                                _currentDuration.value += 1
                                msCounter = 0
                            }
                            val amp = voiceRecorderManager.maxAmplitude()
                            // Normalize to float between 0.0 and 1.0 (max range approx 32767)
                            val normAmp = (amp.toFloat() / 32768f).coerceIn(0.01f, 1.0f)
                            sampleHistory.add(normAmp)
                            if (sampleHistory.size > 50) {
                                sampleHistory.removeAt(0)
                            }
                            _amplitudes.value = sampleHistory.toList()
                        }
                    }
                }
            }
        }
    }

    fun pauseRecording() {
        if (voiceRecorderManager.pauseRecording()) {
            _isPaused.value = true
        }
    }

    fun resumeRecording() {
        if (voiceRecorderManager.resumeRecording()) {
            _isPaused.value = false
        }
    }

    fun stopAndSaveRecording(customTitle: String? = null, type: String = "VOICE", contactName: String? = null, tag: String? = "عام") {
        viewModelScope.launch {
            recorderJob?.cancel()
            val result = voiceRecorderManager.stopRecording()
            _isRecording.value = false
            _isPaused.value = false
            _currentDuration.value = 0L

            if (result != null) {
                val durationSec = result.durationSeconds.coerceAtLeast(1L)
                val defaultTitle = if (type == "CALL") {
                    "مكالمة - ${contactName ?: "غير معروف"}"
                } else {
                    "تسجيل مذكرات ${System.currentTimeMillis() % 10000}"
                }

                val finalTitle = customTitle ?: defaultTitle
                val entity = RecordingEntity(
                    title = finalTitle,
                    filePath = result.filePath,
                    durationSeconds = durationSec,
                    timestamp = System.currentTimeMillis(),
                    sizeBytes = result.sizeBytes,
                    isFavorite = false,
                    type = type,
                    contactName = contactName,
                    audioQuality = _selectedQuality.value,
                    folderTag = tag
                )
                repository.insertRecording(entity)
            }
        }
    }

    fun cancelRecording() {
        recorderJob?.cancel()
        voiceRecorderManager.cancelRecording()
        _isRecording.value = false
        _isPaused.value = false
        _currentDuration.value = 0L
    }

    // --- Playback Handling ---

    fun playRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            if (_playingId.value == recording.id) {
                // Already playing this one, toggle play/pause
                mediaPlayer?.let {
                    if (it.isPlaying) {
                        it.pause()
                        _playingId.value = null // signify paused state
                    } else {
                        it.start()
                        _playingId.value = recording.id
                        monitorPlayback()
                    }
                }
                return@launch
            }

            // Stop any current playing first
            stopPlayback()

            val file = File(recording.filePath)
            if (!file.exists()) {
                Log.e("RecorderViewModel", "Audio file not found at ${recording.filePath}")
                return@launch
            }

            try {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(recording.filePath)
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        playbackParams = playbackParams.setSpeed(_playbackSpeed.value)
                    }
                    prepare()
                    start()
                }
                _playingId.value = recording.id
                monitorPlayback()
            } catch (e: Exception) {
                Log.e("RecorderViewModel", "Playback initiation failed", e)
            }
        }
    }

    private fun monitorPlayback() {
        playerTimerJob?.cancel()
        playerTimerJob = viewModelScope.launch {
            val player = mediaPlayer ?: return@launch
            val duration = player.duration.toFloat().coerceAtLeast(1f)
            while (_playingId.value != null && player.isPlaying) {
                val current = player.currentPosition.toFloat()
                _playbackPosition.value = current / duration
                _playbackTimeCurrent.value = player.currentPosition / 1000L
                delay(150)
            }
            // Finished or stopped
            if (!player.isPlaying && _playbackPosition.value >= 0.95f) {
                _playingId.value = null
                _playbackPosition.value = 0f
                _playbackTimeCurrent.value = 0L
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        mediaPlayer?.let {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                try {
                    it.playbackParams = it.playbackParams.setSpeed(speed)
                } catch (e: Exception) {
                    Log.e("RecorderViewModel", "Failed to change speed", e)
                }
            }
        }
    }

    fun stopPlayback() {
        playerTimerJob?.cancel()
        mediaPlayer?.let {
            try {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            } catch (_: Exception) {}
        }
        mediaPlayer = null
        _playingId.value = null
        _playbackPosition.value = 0f
        _playbackTimeCurrent.value = 0L
    }

    fun seekPlaybackProgress(progress: Float) {
        mediaPlayer?.let { player ->
            val duration = player.duration
            val newPosition = (progress * duration).toInt()
            player.seekTo(newPosition)
            _playbackPosition.value = progress
            _playbackTimeCurrent.value = newPosition / 1000L
        }
    }

    // --- Recording Operations ---

    fun toggleFavorite(recording: RecordingEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(recording.id, !recording.isFavorite)
        }
    }

    fun deleteRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            if (_playingId.value == recording.id) {
                stopPlayback()
            }
            repository.deleteRecording(recording.id)
            val file = File(recording.filePath)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    // --- Speech To Text (STT) Transcription with Gemini ---

    fun transcribeRecording(recording: RecordingEntity, language: String) {
        viewModelScope.launch {
            _transcribingId.value = recording.id
            val file = File(recording.filePath)
            if (!file.exists()) {
                _transcribingId.value = null
                return@launch
            }

            val mimeType = if (recording.filePath.endsWith("3gp")) "audio/3gpp" else "audio/mp4"
            val text = geminiService.transcribeAudio(file, mimeType, language)
            repository.updateTranscription(recording.id, text)
            _transcribingId.value = null
        }
    }

    fun saveEditedTranscription(recordingId: Long, newTranscription: String) {
        viewModelScope.launch {
            repository.updateTranscription(recordingId, newTranscription)
        }
    }

    // --- Text To Speech (TTS) Native Reader & Synthesis ---

    fun speakText(text: String) {
        if (text.isBlank()) return
        stopPlayback()
        _ttsSpeaking.value = true
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                _ttsSpeaking.value = false
            }
            @Deprecated("Deprecated in Java", ReplaceWith("Log.e(\"TTS\", \"Error synthetic speech: \$utteranceId\")"))
            override fun onError(utteranceId: String?) {
                _ttsSpeaking.value = false
            }
        })
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "SpeakUtterance")
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "SpeakUtterance")
    }

    fun stopSpeaking() {
        tts?.stop()
        _ttsSpeaking.value = false
    }

    // Convert textbox text directly to an actual saved sound recording file!
    fun convertTextToAudioFileAndSave(text: String, title: String, tag: String = "هام") {
        if (text.isBlank()) return
        viewModelScope.launch {
            val filename = "TTS_Recording_${System.currentTimeMillis()}.wav"
            val file = File(getApplication<Application>().filesDir, filename)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    Log.d("TTS_Save", "Synthesis started: $utteranceId")
                }

                override fun onDone(utteranceId: String?) {
                    Log.d("TTS_Save", "Synthesis done: $utteranceId, saving to DB")
                    // Wait briefly for file write finish, then add metadata to Room
                    viewModelScope.launch(Dispatchers.IO) {
                        delay(500)
                        if (file.exists() && file.length() > 0) {
                            val size = file.length()
                            // Estimate duration: standard synthesizations have approx 150 words per minute ~ 2.5 words/sec
                            val words = text.split("\\s+".toRegex()).size
                            val durationSec = (words / 2L).coerceAtLeast(2L)

                            val recording = RecordingEntity(
                                title = title,
                                filePath = file.absolutePath,
                                durationSeconds = durationSec,
                                timestamp = System.currentTimeMillis(),
                                sizeBytes = size,
                                isFavorite = false,
                                type = "VOICE",
                                language = _ttsLanguage.value,
                                transcription = text, // Text is stored directly as transcription!
                                audioQuality = "Standard",
                                folderTag = tag
                            )
                            repository.insertRecording(recording)
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    Log.e("TTS_Save", "Synthesis failed")
                }
            })

            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "SynthesisUtterance")
            }
            tts?.synthesizeToFile(text, params, file, "SynthesisUtterance")
        }
    }

    // --- Pin Security Lock ---

    private fun loadPin() {
        val prefs = getApplication<Application>().getSharedPreferences("smart_recorder_prefs", Application.MODE_PRIVATE)
        val savedPin = prefs.getString("security_pin", "") ?: ""
        _appPin.value = savedPin
        if (savedPin.isNotEmpty()) {
            _isLocked.value = true
        }
    }

    fun setSecurityPin(pin: String) {
        val prefs = getApplication<Application>().getSharedPreferences("smart_recorder_prefs", Application.MODE_PRIVATE)
        prefs.edit().putString("security_pin", pin).apply()
        _appPin.value = pin
        _isLocked.value = pin.isNotEmpty()
    }

    fun unlockApp(enteredPin: String): Boolean {
        if (enteredPin == _appPin.value) {
            _isLocked.value = false
            return true
        }
        return false
    }

    fun enableLock() {
        if (_appPin.value.isNotEmpty()) {
            _isLocked.value = true
        }
    }

    // --- Simulated Call Service Toggle ---

    fun toggleVoipCallSimulation() {
        val name = _simulatedContactName.value.trim().ifEmpty { "محمد علي" }
        viewModelScope.launch {
            if (!_isVoipActive.value) {
                _isVoipActive.value = true
                stopPlayback()
                // Stop and save any manual/active recording first so we can reuse the recorder instantly
                if (_isRecording.value) {
                    recorderJob?.cancel()
                    val result = voiceRecorderManager.stopRecording()
                    _isRecording.value = false
                    _isPaused.value = false
                    _currentDuration.value = 0L
                    if (result != null) {
                        val entity = RecordingEntity(
                            title = "تسجيل صوتي ملقط قبل المحاكاة",
                            filePath = result.filePath,
                            durationSeconds = result.durationSeconds.coerceAtLeast(1L),
                            timestamp = System.currentTimeMillis(),
                            sizeBytes = result.sizeBytes,
                            isFavorite = false,
                            type = "VOICE",
                            audioQuality = _selectedQuality.value,
                            folderTag = "عام"
                        )
                        repository.insertRecording(entity)
                    }
                }

                // Start VoIP simulated recording immediately using default stable microphone input
                startRecording(
                    customTitle = "مكالمة واتساب - $name",
                    type = "CALL",
                    contactName = name,
                    forceSource = "Microphone"
                )
            } else {
                _isVoipActive.value = false
                stopAndSaveRecording(
                    customTitle = "مكالمة واتساب - $name",
                    type = "CALL",
                    contactName = name,
                    tag = "مكالمة"
                )
            }
        }
    }

    fun exportToPublicDownloads(recording: RecordingEntity): String? {
        return try {
            val sourceFile = java.io.File(recording.filePath)
            if (!sourceFile.exists()) return null

            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS
            )
            val appDir = java.io.File(downloadsDir, "SmartCallRecorder")
            if (!appDir.exists()) {
                appDir.mkdirs()
            }

            val destFile = java.io.File(appDir, sourceFile.name)
            sourceFile.inputStream().use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            android.util.Log.e("RecorderViewModel", "Failed to export recording file", e)
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPlayback()
        tts?.shutdown()
        voiceRecorderManager.cancelRecording()
        CallRecordingCoordinator.unregisterViewModel()
    }
}
