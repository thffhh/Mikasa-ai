package com.example.device

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsVoiceOption(
    val name: String,
    val languageTag: String,
    val networkRequired: Boolean
)

data class VoiceStatus(
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val ttsReady: Boolean = false,
    val error: String? = null
)

class VoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val _status = MutableStateFlow(VoiceStatus())
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()
    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var recognitionGeneration = 0L

    init {
        try {
            tts = TextToSpeech(appContext) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    runCatching {
                        tts?.language = Locale.US
                        refreshAvailableVoices(tts)
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _status.value = _status.value.copy(speaking = true, error = null)
                            }

                            override fun onDone(utteranceId: String?) {
                                _status.value = _status.value.copy(speaking = false)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _status.value = _status.value.copy(speaking = false)
                            }
                        })
                    }
                    _status.value = _status.value.copy(ttsReady = true)
                } else {
                    _status.value = _status.value.copy(
                        ttsReady = false,
                        error = "Text-to-Speech engine unavailable on this device."
                    )
                }
            }
        } catch (e: Exception) {
            tts = null
            _status.value = _status.value.copy(
                ttsReady = false,
                error = e.localizedMessage ?: "Failed to initialize speech output."
            )
        }
    }

    fun speak(
        text: String,
        languageTag: String = "en-US",
        pitch: Float = 1.0f,
        rate: Float = 1.0f,
        voiceName: String = ""
    ) {
        if (text.isBlank()) return
        val engine = tts
        if (engine == null || !_status.value.ttsReady) {
            _status.value = _status.value.copy(
                error = "Voice output is not ready on this device yet."
            )
            return
        }
        try {
            val locale = Locale.forLanguageTag(languageTag)
            val langResult = engine.setLanguage(locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.language = Locale.US
            }
            engine.setPitch(pitch.coerceIn(0.5f, 2.0f))
            engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
            if (voiceName.isNotBlank()) {
                val selectedVoice = engine.voices?.firstOrNull { it.name == voiceName }
                if (selectedVoice != null) {
                    engine.voice = selectedVoice
                } else {
                    _status.value = _status.value.copy(error = "Selected TTS voice is not installed. Using the device default voice.")
                }
            }
            engine.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "mikasa_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            _status.value = _status.value.copy(
                speaking = false,
                error = e.localizedMessage ?: "Unable to speak text aloud."
            )
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        _status.value = _status.value.copy(speaking = false)
    }

    private fun refreshAvailableVoices(engine: TextToSpeech?) {
        _availableVoices.value = runCatching {
            engine?.voices.orEmpty()
                .map { voice ->
                    TtsVoiceOption(
                        name = voice.name,
                        languageTag = voice.locale.toLanguageTag(),
                        networkRequired = voice.isNetworkConnectionRequired
                    )
                }
                .distinctBy { it.name }
                .sortedWith(compareBy<TtsVoiceOption> { it.languageTag }.thenBy { it.name })
        }.getOrDefault(emptyList())
    }

    fun startListening(languageTag: String = "en-US", onFinalResult: (String) -> Unit) {
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrElse { false }
        if (!available) {
            _status.value = _status.value.copy(
                listening = false,
                error = "Speech recognition service is not installed or enabled on this device."
            )
            return
        }
        stopSpeaking()
        stopListening()
        val sessionId = ++recognitionGeneration
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (sessionId != recognitionGeneration) return
                    _status.value = _status.value.copy(listening = true, error = null, partialTranscript = "")
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    if (sessionId != recognitionGeneration) return
                    _status.value = _status.value.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (sessionId != recognitionGeneration) return
                    _status.value = _status.value.copy(listening = false)
                }

                override fun onError(error: Int) {
                    if (sessionId != recognitionGeneration) return
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network error."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try speaking again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Tap again."
                        else -> "Voice recognition error ($error)."
                    }
                    _status.value = _status.value.copy(listening = false, rmsDb = 0f, error = msg)
                }

                override fun onResults(results: Bundle?) {
                    if (sessionId != recognitionGeneration) return
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val finalText = matches?.firstOrNull().orEmpty().trim()
                    _status.value = _status.value.copy(listening = false, partialTranscript = finalText, rmsDb = 0f)
                    if (finalText.isNotBlank()) {
                        onFinalResult(finalText)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (sessionId != recognitionGeneration) return
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    _status.value = _status.value.copy(partialTranscript = partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _status.value = _status.value.copy(
                listening = false,
                rmsDb = 0f,
                error = e.localizedMessage ?: "Failed to start voice recognition."
            )
        }
    }

    fun stopListening() {
        recognitionGeneration += 1L
        val recognizer = speechRecognizer
        speechRecognizer = null
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        _status.value = _status.value.copy(listening = false, rmsDb = 0f)
    }

    fun clearError() {
        _status.value = _status.value.copy(error = null)
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        _availableVoices.value = emptyList()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
