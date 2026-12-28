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
private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

data class VoiceOption(
    val name: String,
    val displayLabel: String
)

data class VoiceEngineStatus(
    val isReady: Boolean = false,
    val engineError: Boolean = false,
    val hasVietnameseVoice: Boolean = false,
    val activeEngine: String = "",
    val statusLabel: String = "Đang khởi tạo bộ đọc giọng nói...",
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
    private var triedGoogleFallback: Boolean = false
    private var currentEnginePackage: String? = null

    @Volatile
    private var isReady: Boolean = false
    @Volatile
    private var isInitializing: Boolean = false
    @Volatile
    private var pendingText: String? = null
    @Volatile
    private var pendingRate: Float = 1.05f
    @Volatile
    private var pendingVolume: Float = 1.0f

    // Use USAGE_MEDIA + STREAM_MUSIC so alerts play reliably across phone speakers,
    // car Bluetooth audio, and helmet headsets controlled by the user's Media Volume.
    private val speechAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    init {
        initTtsEngine(enginePackage = null)
        initToneGenerator()
    }

    private fun initToneGenerator() {
        if (toneGenerator != null) return
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize ToneGenerator", e)
        }
    }

    private fun initTtsEngine(enginePackage: String?) {
        isReady = false
        isInitializing = true
        currentEnginePackage = enginePackage
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null

        _status.value = _status.value.copy(
            isReady = false,
            engineError = false,
            statusLabel = if (enginePackage == GOOGLE_TTS_PACKAGE) {
                "Đang kết nối Google Speech (Tiếng Việt)..."
            } else {
                "Đang khởi tạo bộ đọc giọng nói..."
            }
        )

        try {
            tts = if (enginePackage != null) {
                TextToSpeech(appContext, this, enginePackage)
            } else {
                TextToSpeech(appContext, this)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to construct TextToSpeech ($enginePackage)", e)
            isInitializing = false
            if (!triedGoogleFallback && enginePackage != GOOGLE_TTS_PACKAGE) {
                triedGoogleFallback = true
                initTtsEngine(GOOGLE_TTS_PACKAGE)
            } else {
                _status.value = VoiceEngineStatus(
                    isReady = false,
                    engineError = true,
                    hasVietnameseVoice = false,
                    statusLabel = "Không kết nối được bộ đọc TTS trên máy"
                )
            }
        }
    }

    fun ensureInitialized() {
        if (isReady && tts != null) return
        if (isInitializing) return
        triedGoogleFallback = false
        initTtsEngine(enginePackage = null)
    }

    fun isMediaVolumeMuted(): Boolean {
        val am = audioManager ?: return false
        return runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 }.getOrDefault(false)
    }

    override fun onInit(statusCode: Int) {
        isInitializing = false
        if (statusCode != TextToSpeech.SUCCESS) {
            Log.w(TAG, "TTS onInit failed with code=$statusCode (engine=$currentEnginePackage)")
            if (!triedGoogleFallback && currentEnginePackage != GOOGLE_TTS_PACKAGE) {
                triedGoogleFallback = true
                initTtsEngine(GOOGLE_TTS_PACKAGE)
                return
            }
            isReady = false
            _status.value = VoiceEngineStatus(
                isReady = false,
                engineError = true,
                hasVietnameseVoice = false,
                statusLabel = "Bộ đọc giọng nói chưa sẵn sàng — hãy kiểm tra cài đặt TTS"
            )
            return
        }

        val engine = tts ?: return
        val resolvedEngine = currentEnginePackage ?: runCatching { engine.defaultEngine }.getOrNull().orEmpty()

        val viLocale = Locale.Builder().setLanguage("vi").setRegion("VN").build()
        val langResult = runCatching { engine.setLanguage(viLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val hasViLang = langResult != TextToSpeech.LANG_MISSING_DATA &&
            langResult != TextToSpeech.LANG_NOT_SUPPORTED

        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val viVoices = voices
            .filter { it.locale.language.equals("vi", ignoreCase = true) }
            .sortedWith(compareBy<Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })

        // Many OEM default engines (Samsung/Xiaomi/Oppo) lack Vietnamese while Google TTS has it.
        if (!hasViLang && viVoices.isEmpty() && !triedGoogleFallback && resolvedEngine != GOOGLE_TTS_PACKAGE) {
            Log.i(TAG, "Default TTS ($resolvedEngine) lacks Vietnamese; trying Google TTS fallback")
            triedGoogleFallback = true
            initTtsEngine(GOOGLE_TTS_PACKAGE)
            return
        }

        engine.setAudioAttributes(speechAudioAttributes)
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
                Log.w(TAG, "TTS utterance error code=$errorCode")
                abandonAudioFocus()
            }
        })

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
            runCatching { engine.language = Locale.getDefault() }
        }

        val hasVietnamese = hasViLang || viVoices.isNotEmpty()
        isReady = true
        val statusText = when {
            hasVietnamese && viVoices.isNotEmpty() ->
                "Sẵn sàng • Đã nhận ${viVoices.size} giọng Tiếng Việt"
            hasVietnamese ->
                "Sẵn sàng • Giọng Tiếng Việt hệ thống"
            else ->
                "Thiếu gói Tiếng Việt — đang dùng giọng mặc định của máy"
        }

        _status.value = VoiceEngineStatus(
            isReady = true,
            engineError = false,
            hasVietnameseVoice = hasVietnamese,
            activeEngine = resolvedEngine,
            statusLabel = statusText,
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
        initToneGenerator()
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play overspeed tone", e)
        }
    }

    fun playAlertChime(enabled: Boolean = true) {
        if (!enabled) return
        initToneGenerator()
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
    ): Boolean {
        if (!enabled || text.isBlank()) return false
        if (!isReady || tts == null) {
            pendingText = text
            pendingRate = rate
            pendingVolume = volume
            ensureInitialized()
            return false
        }
        val engine = tts ?: return false
        return try {
            requestAudioFocus()
            engine.setSpeechRate(rate.coerceIn(0.75f, 1.5f))
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.3f, 1.0f))
            }
            val result = engine.speak(text, queueMode, params, "vietdrive_${System.currentTimeMillis()}")
            if (result == TextToSpeech.ERROR) {
                Log.w(TAG, "TTS speak returned ERROR; reinitializing engine")
                pendingText = text
                pendingRate = rate
                pendingVolume = volume
                isReady = false
                ensureInitialized()
                false
            } else {
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed", e)
            abandonAudioFocus()
            false
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(speechAudioAttributes)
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
        isInitializing = false
    }
}
