package com.example.coach

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.chess.ChessBot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class CoachVoiceManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.w("CoachVoice", "TTS unavailable: ${e.message}")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale.US)
            isReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        if (next) stop()
    }

    fun speak(text: String, coach: GrandmasterCoach) {
        if (_isMuted.value || !isReady || text.isBlank()) return
        try {
            tts?.setPitch(coach.speechPitch)
            tts?.setSpeechRate(coach.speechRate)
            _isSpeaking.value = true
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "coach_${coach.id}_${System.currentTimeMillis()}")
            _isSpeaking.value = false
        } catch (e: Exception) {
            _isSpeaking.value = false
            Log.w("CoachVoice", "Failed to speak voiceline: ${e.message}")
        }
    }

    fun speakBot(text: String, bot: ChessBot, flushQueue: Boolean = true) {
        if (_isMuted.value || !isReady || text.isBlank()) return
        try {
            tts?.setPitch(bot.speechPitch)
            tts?.setSpeechRate(bot.speechRate)
            _isSpeaking.value = true
            val mode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(text, mode, null, "bot_${bot.id}_${System.currentTimeMillis()}")
            _isSpeaking.value = false
        } catch (e: Exception) {
            _isSpeaking.value = false
            Log.w("CoachVoice", "Failed to speak bot voiceline: ${e.message}")
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        } finally {
            _isSpeaking.value = false
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }
}
