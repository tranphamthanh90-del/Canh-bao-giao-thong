package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "VoiceAlertManager"

data class VoiceOption(
    val name: String,
    val displayLabel: String
)

data class VoiceEngineStatus(
    val isReady: Boolean = false,
    val hasVietnameseVoice: Boolean = false,
    val availableVietnameseVoices: List<VoiceOption> = emptyList()
)

class VoiceAlertManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _status = MutableStateFlow(VoiceEngineStatus())
    val status: StateFlow<VoiceEngineStatus> = _status.asStateFlow()

    private var tts: TextToSpeech? = null
    private var toneGenerator: ToneGenerator? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var viVoicesMap: Map<String, Voice> = emptyMap()

    @Volatile
    private var isReady: Boolean = false
    @Volatile
    private var pendingText: String? = null
    @Volatile
    private var pendingRate: Float = 1.05f
    @Volatile
    private var pendingVolume: Float = 1.0f

    private val navAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize TextToSpeech", e)
        }
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize ToneGenerator", e)
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode != TextToSpeech.SUCCESS) {
            _status.value = VoiceEngineStatus(isReady = false, hasVietnameseVoice = false)
            return
        }
        val engine = tts ?: return
        engine.setAudioAttributes(navAudioAttributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                abandonAudioFocus()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                abandonAudioFocus()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                abandonAudioFocus()
            }
        })

        val viLocale = Locale.Builder().setLanguage("vi").setRegion("VN").build()
        val langResult = engine.setLanguage(viLocale)
        val hasViLang = langResult != TextToSpeech.LANG_MISSING_DATA &&
            langResult != TextToSpeech.LANG_NOT_SUPPORTED

        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val viVoices = voices
            .filter { it.locale.language.equals("vi", ignoreCase = true) }
            .sortedWith(compareBy<Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })

        viVoicesMap = viVoices.associateBy { it.name }
        val voiceOptions = viVoices.mapIndexed { idx, voice ->
            val qualityTag = if (voice.isNetworkConnectionRequired) "Trực tuyến" else "Ngoại tuyến"
            VoiceOption(
                name = voice.name,
                displayLabel = "Giọng Việt ${idx + 1} ($qualityTag)"
            )
        }

        if (viVoices.isNotEmpty()) {
            // Prefer first local (offline) Vietnamese voice so it works reliably on the road
            runCatching { engine.voice = viVoices.first() }
        } else if (!hasViLang) {
            engine.language = Locale.getDefault()
        }

        isReady = true
        _status.value = VoiceEngineStatus(
            isReady = true,
            hasVietnameseVoice = hasViLang || viVoices.isNotEmpty(),
            availableVietnameseVoices = voiceOptions
        )

        val queued = pendingText
        if (!queued.isNullOrBlank()) {
            pendingText = null
            speakVietnamese(
                text = queued,
                enabled = true,
                rate = pendingRate,
                volume = pendingVolume
            )
        }
    }

    fun applyPreferredVoice(voiceName: String) {
        if (!isReady || voiceName.isBlank()) return
        val voice = viVoicesMap[voiceName] ?: return
        runCatching { tts?.voice = voice }
    }

    fun playOverspeedBeep(enabled: Boolean = true) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play overspeed tone", e)
        }
    }

    fun playAlertChime(enabled: Boolean = true) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 180)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play alert chime", e)
        }
    }

    fun speakVietnamese(
        text: String,
        enabled: Boolean,
        rate: Float = 1.05f,
        volume: Float = 1.0f,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH
    ) {
        if (!enabled || text.isBlank()) return
        if (!isReady) {
            pendingText = text
            pendingRate = rate
            pendingVolume = volume
            return
        }
        val engine = tts ?: return
        try {
            requestAudioFocus()
            engine.setSpeechRate(rate.coerceIn(0.75f, 1.5f))
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.3f, 1.0f))
            }
            engine.speak(text, queueMode, params, "vietdrive_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed", e)
            abandonAudioFocus()
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(navAudioAttributes)
                    .setWillPauseWhenDucked(false)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        abandonAudioFocus()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        tts = null
        toneGenerator = null
        isReady = false
    }
}
