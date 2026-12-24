package com.liuzhi.android.data.repo

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.liuzhi.android.core.net.ApiException
import com.liuzhi.android.data.dto.ChatMetaDto
import okio.BufferedSource

/**
 * 问答 SSE 事件读取器：按空行切事件，事件内拼接多行 `data:`，分发 delta / meta / done / error。
 * 不依赖 Android，便于直接用 MockWebServer 做单测。
 */
class ChatSseReader(
    private val gson: Gson = Gson(),
    private val onDelta: (String) -> Unit = {},
    private val onMeta: (ChatMetaDto) -> Unit = {}
) {

    /** 读取到 done 返回 true；流自然结束但未见 done 返回 false。error 事件抛 ApiException。 */
    fun read(source: BufferedSource): Boolean {
        val buffer = StringBuilder()
        var finished = false
        while (!finished) {
            val line = source.readUtf8Line() ?: break
            if (line.isEmpty()) {
                if (buffer.isNotEmpty()) {
                    finished = dispatch(buffer.toString())
                    buffer.setLength(0)
                }
                continue
            }
            if (!line.startsWith("data:")) continue
            if (buffer.isNotEmpty()) buffer.append('\n')
            buffer.append(line.removePrefix("data:").trimStart())
        }
        if (!finished && buffer.isNotEmpty()) {
            finished = dispatch(buffer.toString())
        }
        return finished
    }

    private fun dispatch(payload: String): Boolean {
        val obj = runCatching { JsonParser.parseString(payload).asJsonObject }.getOrNull() ?: return false
        return when (obj.get("type")?.asString) {
            "delta" -> {
                onDelta(obj.get("text")?.asString.orEmpty())
                false
            }
            "meta" -> {
                onMeta(gson.fromJson(obj, ChatMetaDto::class.java))
                false
            }
            "done" -> true
            "error" -> throw ApiException(-1, obj.get("message")?.asString ?: "问答失败")
            else -> false
        }
    }
}