package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.AnisLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VoiceNoteFile(
    val name: String,
    val path: String,
    val sizeKb: Long,
    val createdLabel: String
)

class AnisVoiceEngine(private val context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private val _assameseVoiceSupported = MutableStateFlow(false)
    val assameseVoiceSupported: StateFlow<Boolean> = _assameseVoiceSupported.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _isRecordingNote = MutableStateFlow(false)
    val isRecordingNote: StateFlow<Boolean> = _isRecordingNote.asStateFlow()

    private var currentSpeechRate: Float = 1.0f
    private var currentLanguage: AnisLanguage = AnisLanguage.ENGLISH

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
            _voiceError.value = "Text-to-Speech initialization failed: ${e.localizedMessage}"
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            _ttsReady.value = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
            val asResult = tts?.isLanguageAvailable(Locale.forLanguageTag("as-IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            _assameseVoiceSupported.value = asResult >= TextToSpeech.LANG_AVAILABLE
            applyLanguageAndSpeed(currentLanguage, currentSpeechRate)
        } else {
            _ttsReady.value = false
            _voiceError.value = "Text-to-Speech engine unavailable on this device."
        }
    }

    fun applyLanguageAndSpeed(language: AnisLanguage, rate: Float) {
        currentLanguage = language
        currentSpeechRate = rate.coerceIn(0.5f, 2.0f)
        val engine = tts ?: return
        engine.setSpeechRate(currentSpeechRate)
        val targetLocale = Locale.forLanguageTag(language.code)
        val avail = engine.isLanguageAvailable(targetLocale)
        if (avail >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = targetLocale
        } else {
            engine.language = Locale.forLanguageTag("en-IN")
        }
    }

    fun speak(text: String, language: AnisLanguage = currentLanguage, rate: Float = currentSpeechRate) {
        if (text.isBlank()) return
        val engine = tts ?: return
        if (!_ttsReady.value) return
        applyLanguageAndSpeed(language, rate)
        val cleaned = text.replace(Regex("[*#`_]"), "").take(2500)
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "anis_utterance_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(
        language: AnisLanguage,
        preferOffline: Boolean,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable()) {
            val msg = "Android speech recognition service is unavailable on this device."
            _voiceError.value = msg
            onError(msg)
            return
        }
        stopSpeaking()
        stopListening()
        _voiceError.value = null
        _partialTranscript.value = ""

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _isListening.value = false
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _rmsLevel.value = 0f
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio capture error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network timeout during speech recognition. Try Offline Mode."
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Speak clearly and try again."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy; retrying shortly."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out with no speech."
                    else -> "Speech recognition error ($error)."
                }
                _voiceError.value = message
                onError(message)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _rmsLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                _partialTranscript.value = transcript
                if (transcript.isNotEmpty()) {
                    onFinalResult(transcript)
                } else {
                    onError("No speech recognized.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrEmpty()) {
                    _partialTranscript.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.code)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            val msg = e.localizedMessage ?: "Unable to start microphone."
            _voiceError.value = msg
            onError(msg)
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    private fun voiceNotesDir(): File = File(appContext.filesDir, "voice_notes").apply { mkdirs() }

    fun startVoiceNoteRecording(): Result<String> {
        return try {
            stopVoiceNoteRecording()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(voiceNotesDir(), "ANIS_Note_$stamp.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _isRecordingNote.value = true
            Result.success(outFile.name)
        } catch (e: Exception) {
            _isRecordingNote.value = false
            Result.failure(e)
        }
    }

    fun stopVoiceNoteRecording(): Boolean {
        val wasRecording = _isRecordingNote.value
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
        _isRecordingNote.value = false
        return wasRecording
    }

    fun listVoiceNotes(): List<VoiceNoteFile> {
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        return voiceNotesDir().listFiles()
            ?.filter { it.isFile && it.name.endsWith(".m4a") }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                VoiceNoteFile(
                    name = it.name,
                    path = it.absolutePath,
                    sizeKb = (it.length() / 1024L).coerceAtLeast(1L),
                    createdLabel = sdf.format(Date(it.lastModified()))
                )
            } ?: emptyList()
    }

    fun playVoiceNote(path: String): Result<Unit> {
        return try {
            stopVoiceNotePlayback()
            val player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()
            }
            mediaPlayer = player
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun stopVoiceNotePlayback() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun deleteVoiceNote(path: String): Boolean = File(path).delete()

    fun release() {
        stopListening()
        stopSpeaking()
        stopVoiceNoteRecording()
        stopVoiceNotePlayback()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    companion object {
        private const val TAG = "AnisVoiceEngine"
    }
}
