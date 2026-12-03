package com.example.device

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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

data class TtsSpeechProgress(
    val sequence: Long = 0L,
    val viseme: String = "REST",
    val spokenRange: String = ""
)

class VoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val _status = MutableStateFlow(VoiceStatus())
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()
    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()
    private val _speechProgress = MutableStateFlow(TtsSpeechProgress())
    val speechProgress: StateFlow<TtsSpeechProgress> = _speechProgress.asStateFlow()

    @Volatile private var activeSpeechText: String = ""
    @Volatile private var activeUtteranceId: String = ""
    private var speechSequence = 0L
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
                                if (utteranceId != activeUtteranceId) return
                                _status.value = _status.value.copy(speaking = true, error = null)
                                publishSpeechProgress("REST", "")
                            }

                            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                                if (utteranceId != activeUtteranceId) return
                                val safeStart = start.coerceIn(0, activeSpeechText.length)
                                val safeEnd = end.coerceIn(safeStart, activeSpeechText.length)
                                val spokenRange = activeSpeechText.substring(safeStart, safeEnd)
                                publishSpeechProgress(visemeFor(spokenRange), spokenRange)
                            }

                            override fun onDone(utteranceId: String?) {
                                if (utteranceId != activeUtteranceId) return
                                _status.value = _status.value.copy(speaking = false)
                                publishSpeechProgress("REST", "")
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                if (utteranceId != activeUtteranceId) return
                                _status.value = _status.value.copy(speaking = false)
                                publishSpeechProgress("REST", "")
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
        voiceName: String = "",
        gender: String = ""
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
            val voices = engine.voices.orEmpty()
            val selectedVoice = if (voiceName.isNotBlank()) {
                voices.firstOrNull { it.name == voiceName }
            } else {
                val wantedGender = gender.lowercase(Locale.ROOT)
                voices.asSequence()
                    .filter { it.locale.language.equals(locale.language, ignoreCase = true) }
                    .sortedByDescending { it.quality }
                    .firstOrNull { voice ->
                        val voiceLabel = voice.name.lowercase(Locale.ROOT)
                        when (wantedGender) {
                            "female" -> voiceLabel.contains("female") || voiceLabel.contains("woman") || voiceLabel.contains("fem")
                            "male" -> !voiceLabel.contains("female") && (
                                voiceLabel.contains("male") || voiceLabel.contains("man") || voiceLabel.contains("masc")
                            )
                            else -> false
                        }
                    }
            }
            if (selectedVoice != null) {
                engine.voice = selectedVoice
            } else if (voiceName.isNotBlank()) {
                _status.value = _status.value.copy(error = "Selected TTS voice is not installed. Using the device default voice.")
            }
            val utteranceText = text.take(3500)
            val utteranceId = "mikasa_${System.currentTimeMillis()}"
            activeSpeechText = utteranceText
            activeUtteranceId = utteranceId
            publishSpeechProgress("REST", "")
            engine.speak(utteranceText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } catch (e: Exception) {
            _status.value = _status.value.copy(
                speaking = false,
                error = e.localizedMessage ?: "Unable to speak text aloud."
            )
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        activeSpeechText = ""
        activeUtteranceId = ""
        _status.value = _status.value.copy(speaking = false)
        publishSpeechProgress("REST", "")
    }

    private fun publishSpeechProgress(viseme: String, spokenRange: String) {
        speechSequence += 1L
        _speechProgress.value = TtsSpeechProgress(
            sequence = speechSequence,
            viseme = viseme,
            spokenRange = spokenRange.take(80)
        )
    }

    // Android TTS range callbacks provide text timing, not guaranteed phoneme timing.
    // This maps the latest vowel in each range to a facial viseme as a clearly approximate fallback.
    private fun visemeFor(range: String): String {
        val normalized = range.lowercase(Locale.ROOT)
        val vowel = normalized.lastOrNull { it in "aáàâআাঅঅোওউূoóôuúeéiíএেঈইিী" }
            ?: return "REST"
        return when (vowel) {
            'a', 'á', 'à', 'â', 'আ', 'া', 'অ' -> "A"
            'o', 'ó', 'ô', 'u', 'ú', 'ও', 'ো', 'উ', 'ূ' -> "O"
            'e', 'é', 'i', 'í', 'এ', 'ে', 'ঈ', 'ই', 'ি', 'ী' -> "E"
            else -> "REST"
        }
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
