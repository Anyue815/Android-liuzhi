package com.liuzhi.android.core.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * 点按式录音：点一下开始、再点一下结束，产出 m4a（后端 /api/recognition/voice 支持 m4a）。
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var target: File? = null

    val isRecording: Boolean
        get() = recorder != null

    fun start(): File {
        stopQuietly()
        val file = File(context.cacheDir, "voice-${System.currentTimeMillis()}.m4a")
        val created = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        created.setAudioSource(MediaRecorder.AudioSource.MIC)
        created.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        created.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        created.setAudioChannels(1)
        created.setAudioSamplingRate(16000)
        created.setAudioEncodingBitRate(32000)
        created.setOutputFile(file.absolutePath)
        created.prepare()
        created.start()
        recorder = created
        target = file
        return file
    }

    fun stop(): File? {
        val current = recorder ?: return null
        recorder = null
        val file = target
        target = null
        runCatching { current.stop() }
        runCatching { current.release() }
        return file?.takeIf { it.exists() && it.length() > 0 }
    }

    fun cancel() {
        val current = recorder
        recorder = null
        runCatching { current?.stop() }
        runCatching { current?.release() }
        target?.delete()
        target = null
    }

    private fun stopQuietly() {
        val current = recorder ?: return
        recorder = null
        runCatching { current.stop() }
        runCatching { current.release() }
    }
}
