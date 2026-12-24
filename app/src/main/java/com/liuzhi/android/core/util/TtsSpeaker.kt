package com.liuzhi.android.core.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * 语音播报：状态机与小程序 utils/tts.js 对齐（idle / playing / paused），
 * 初始化未完成时的播报请求先入队，就绪后补播。
 */
class TtsSpeaker(private val context: Context) {

    private var engine: TextToSpeech? = null
    private var ready = false
    private val pending = mutableListOf<String>()

    fun init(onReady: (() -> Unit)? = null) {
        if (engine != null) return
        engine = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                engine?.language = Locale.CHINA
                engine?.setSpeechRate(0.95f)
                pending.forEach { speakNow(it) }
                pending.clear()
            }
            onReady?.invoke()
        }
    }

    fun isReady(): Boolean = ready

    fun speak(text: String) {
        val content = text.trim()
        if (content.isEmpty()) return
        if (!ready) {
            pending.clear()
            pending.add(content)
            return
        }
        speakNow(content)
    }

    private fun speakNow(text: String) {
        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "liuzhi-tts")
    }

    fun stop() {
        pending.clear()
        runCatching { engine?.stop() }
    }

    fun release() {
        pending.clear()
        runCatching { engine?.stop() }
        runCatching { engine?.shutdown() }
        engine = null
        ready = false
    }
}
