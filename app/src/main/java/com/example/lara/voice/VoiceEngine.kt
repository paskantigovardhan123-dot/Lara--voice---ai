package com.example.lara.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "LaraVoiceEngine"

data class VoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isFemaleLikely: Boolean,
)

class VoiceEngine(
    private val context: Context,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String, Boolean) -> Unit,
    private val onSpeechError: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private var wakeModeActive = false
    private var continuousSession = false
    private var activeLanguageSetting = "auto"
    private var preferredVoiceName = ""
    private var pendingSpeakText: Pair<String, String>? = null
    private var isCurrentlySpeaking = false

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isCurrentlySpeaking = true
                    mainHandler.post { onSpeakingChanged(true) }
                }

                override fun onDone(utteranceId: String?) {
                    isCurrentlySpeaking = false
                    mainHandler.post {
                        onSpeakingChanged(false)
                        if (wakeModeActive) {
                            mainHandler.postDelayed({ startListeningInternal(fromWake = true) }, 250L)
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isCurrentlySpeaking = false
                    mainHandler.post {
                        onSpeakingChanged(false)
                        if (wakeModeActive) {
                            mainHandler.postDelayed({ startListeningInternal(fromWake = true) }, 600L)
                        }
                    }
                }
            })
            refreshVoices()
            pendingSpeakText?.let { (text, lang) ->
                pendingSpeakText = null
                speak(text, lang)
            }
        } else {
            Log.e(TAG, "TextToSpeech init failed with status=$status")
        }
    }

    private fun refreshVoices() {
        val engine = tts ?: return
        val supportedLangs = setOf("en", "te", "hi")
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
            .filter { it.locale.language in supportedLangs }
            .sortedWith(
                compareByDescending<Voice> { isFemaleVoice(it) }
                    .thenBy { it.locale.language }
                    .thenBy { it.name },
            )
            .map { voice ->
                val tag = voice.locale.toLanguageTag()
                val female = isFemaleVoice(voice)
                val friendlyLang = when (voice.locale.language) {
                    "te" -> "Telugu"
                    "hi" -> "Hindi"
                    else -> "English (${voice.locale.country.ifBlank { "Global" }})"
                }
                VoiceOption(
                    name = voice.name,
                    label = "$friendlyLang · ${if (female) "Female" else "Voice"} · ${voice.name.substringAfterLast('#').take(14)}",
                    localeTag = tag,
                    isFemaleLikely = female,
                )
            }
        _availableVoices.value = voices
    }

    private fun isFemaleVoice(voice: Voice): Boolean {
        val n = voice.name.lowercase(Locale.ROOT)
        return listOf("female", "woman", "sfg", "tpd", "iol", "iob", "samantha", "karen", "moira", "lekha", "te-in", "hi-in").any {
            n.contains(it)
        } || n.endsWith("-f") || n.contains("#female")
    }

    fun updateConfig(languageSetting: String, voiceName: String, wakeEnabled: Boolean) {
        activeLanguageSetting = languageSetting
        preferredVoiceName = voiceName
        val changedWake = wakeModeActive != wakeEnabled
        wakeModeActive = wakeEnabled
        if (changedWake) {
            if (wakeEnabled && !isCurrentlySpeaking) {
                startListeningInternal(fromWake = true)
            } else if (!wakeEnabled && continuousSession) {
                stopListening()
            }
        }
    }

    fun startPushToTalk() {
        stopSpeaking()
        startListeningInternal(fromWake = false)
    }

    private fun startListeningInternal(fromWake: Boolean) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onSpeechError("Speech recognition is not available on this device.")
                return@post
            }
            if (isCurrentlySpeaking && fromWake) {
                return@post
            }
            continuousSession = fromWake
            destroyRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true)
                }

                override fun onBeginningOfSpeech() {
                    onListeningChanged(true)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _rmsLevel.value = 0f
                    onListeningChanged(false)
                }

                override fun onError(error: Int) {
                    _rmsLevel.value = 0f
                    onListeningChanged(false)
                    if (fromWake && wakeModeActive && !isCurrentlySpeaking) {
                        val delay = if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            350L
                        } else {
                            1200L
                        }
                        mainHandler.postDelayed({
                            if (wakeModeActive && !isCurrentlySpeaking) {
                                startListeningInternal(fromWake = true)
                            }
                        }, delay)
                        return
                    }
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that. Please tap the orb and try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the orb to speak."
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Please check permissions."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network unavailable. You can type your command below."
                        else -> "Voice input paused. Tap the orb to retry."
                    }
                    if (!fromWake) {
                        onSpeechError(message)
                    }
                }

                override fun onResults(results: Bundle?) {
                    _rmsLevel.value = 0f
                    onListeningChanged(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val transcript = matches.firstOrNull().orEmpty().trim()
                    if (transcript.isNotEmpty()) {
                        onFinalTranscript(transcript, fromWake)
                    } else if (fromWake && wakeModeActive && !isCurrentlySpeaking) {
                        mainHandler.postDelayed({ startListeningInternal(fromWake = true) }, 400L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        onPartialTranscript(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val localeTag = when (activeLanguageSetting) {
                "te-IN" -> "te-IN"
                "hi-IN" -> "hi-IN"
                "en-IN", "en-US" -> activeLanguageSetting
                else -> Locale.getDefault().toLanguageTag().let { tag ->
                    if (tag.startsWith("te") || tag.startsWith("hi") || tag.startsWith("en")) tag else "en-IN"
                }
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            runCatching {
                sr.startListening(intent)
            }.onFailure {
                onListeningChanged(false)
                if (!fromWake) {
                    onSpeechError("Could not start microphone listening.")
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            _rmsLevel.value = 0f
            continuousSession = false
            runCatching { recognizer?.stopListening() }
            destroyRecognizer()
            onListeningChanged(false)
        }
    }

    fun speak(text: String, languageCode: String = "en") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!isTtsReady) {
            pendingSpeakText = clean to languageCode
            return
        }
        val engine = tts ?: return
        stopListening()

        val targetLocale = when (languageCode.lowercase(Locale.ROOT).take(2)) {
            "te" -> Locale("te", "IN")
            "hi" -> Locale("hi", "IN")
            else -> Locale("en", "IN")
        }

        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val selectedVoice = voices.firstOrNull { it.name == preferredVoiceName }
            ?: voices.filter { it.locale.language == targetLocale.language }
                .sortedByDescending { isFemaleVoice(it) }
                .firstOrNull()

        if (selectedVoice != null) {
            engine.voice = selectedVoice
        } else {
            val availability = engine.isLanguageAvailable(targetLocale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = targetLocale
            } else {
                engine.language = Locale.US
            }
        }

        engine.setPitch(1.06f)
        engine.setSpeechRate(1.06f)
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        isCurrentlySpeaking = false
        onSpeakingChanged(false)
    }

    fun stripWakeWord(transcript: String): String? {
        val trimmed = transcript.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val wakePrefixes = listOf("hey lara", "ok lara", "lara", "లారా", "लारा")
        for (prefix in wakePrefixes) {
            if (lower == prefix) return ""
            if (lower.startsWith("$prefix ") || lower.startsWith("$prefix,") || lower.startsWith("$prefix:")) {
                return trimmed.substring(prefix.length).trimStart(',', ':', ' ', '.')
            }
            val idx = lower.indexOf(" $prefix ")
            if (idx >= 0) {
                return trimmed.substring(idx + prefix.length + 2).trim()
            }
        }
        return null
    }

    private fun destroyRecognizer() {
        runCatching {
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    fun release() {
        wakeModeActive = false
        destroyRecognizer()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
