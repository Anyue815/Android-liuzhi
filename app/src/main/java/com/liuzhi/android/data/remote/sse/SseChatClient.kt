package com.liuzhi.android.data.remote.sse

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.Environment
import com.liuzhi.android.data.remote.TokenProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 问答流式传输（POST /api/ai/chat，text/event-stream）。
 *
 * 解析规则按 SSE 规范：事件以空行分隔，data 行可能有多个，拼接后按 JSON 解析。
 * 取消：协程被取消时关闭 response 并 cancel call，后端连接同时断开。
 */
class SseChatClient(
    private val baseUrl: String = Environment.baseUrl,
    private val httpClient: OkHttpClient = defaultClient(),
    private val tokenProvider: () -> TokenProvider = { ApiClient.tokenProvider }
) {

    private val gson = Gson()

    fun chat(
        message: String,
        history: List<ChatMessageDto> = emptyList(),
        image: ChatImageDto? = null
    ): Flow<ChatEvent> = flow {
        val payload = ChatRequestBody(
            message = message,
            // 后端自己只取最后 10 条，这里不重复裁剪，避免两边口径不一致
            history = history,
            image = image
        )

        val request = Request.Builder()
            .url(endpoint())
            .post(gson.toJson(payload).toRequestBody(JSON_MEDIA_TYPE))
            .header("Accept", "text/event-stream")
            .apply {
                tokenProvider().currentToken()?.takeIf { it.isNotBlank() }?.let {
                    header("Authorization", "Bearer $it")
                }
            }
            .build()

        val call = httpClient.newCall(request)
        var response: Response? = null

        try {
            response = call.execute()

            when {
                response.code == 401 -> {
                    tokenProvider().onUnauthorized()
                    emit(ChatEvent.Error("登录已失效，请重新登录"))
                    return@flow
                }
                !response.isSuccessful -> {
                    emit(ChatEvent.Error("服务返回异常（${response.code}）"))
                    return@flow
                }
            }

            val body = response.body
            if (body == null) {
                emit(ChatEvent.Error("服务返回内容为空"))
                return@flow
            }

            val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
            val dataBuffer = StringBuilder()

            while (true) {
                if (!currentCoroutineContext().isActive) return@flow
                val line = reader.readLine() ?: break

                if (line.isEmpty()) {
                    // 空行 = 一个事件结束
                    if (dataBuffer.isNotEmpty()) {
                        val raw = dataBuffer.toString().trim()
                        dataBuffer.setLength(0)
                        when (val event = parse(raw)) {
                            null -> Unit
                            else -> {
                                emit(event)
                                if (event is ChatEvent.Done) return@flow
                            }
                        }
                    }
                    continue
                }
                // 只取 data 行；event:/id:/retry: 后端未使用，忽略
                if (line.startsWith("data:")) {
                    if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                    dataBuffer.append(line.removePrefix("data:").trim())
                }
            }

            // 流未以空行收尾时，处理最后残留的一条
            if (dataBuffer.isNotEmpty()) {
                parse(dataBuffer.toString().trim())?.let { emit(it) }
            }
        } catch (e: IOException) {
            // 取消导致的 IOException 不当作错误上报，避免"用户主动停止"被提示成网络异常
            if (currentCoroutineContext().isActive) {
                emit(ChatEvent.Error("网络中断，回答可能不完整"))
            }
        } finally {
            response?.close()
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private fun endpoint(): String = "${baseUrl.trimEnd('/')}/api/ai/chat"

    /** 返回 null 表示这条数据不是可识别事件（例如心跳或 [DONE]）。 */
    private fun parse(raw: String): ChatEvent? {
        if (raw.isBlank() || raw == "[DONE]") return ChatEvent.Done
        val json: JsonObject = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull() ?: return null

        return when (json.stringOrNull("type")) {
            "meta" -> ChatEvent.Meta(
                source = json.stringOrNull("source"),
                route = json.stringOrNull("route"),
                refs = json.refs(),
                risk = json.stringOrNull("risk"),
                imageUsed = json.imageUsed()
            )
            "delta" -> json.stringOrNull("text")?.let { ChatEvent.Delta(it) }
            "done" -> ChatEvent.Done
            "error" -> ChatEvent.Error(json.stringOrNull("message") ?: "服务返回错误")
            else -> null
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString

    private fun JsonObject.imageUsed(): Boolean {
        val image = get("image")?.takeIf { it.isJsonObject }?.asJsonObject ?: return false
        return image.get("used")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
    }

    private fun JsonObject.refs(): List<RefDto> {
        val array = get("refs")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.asJsonObject?.let { obj ->
                RefDto(
                    table = obj.stringOrNull("table"),
                    title = obj.stringOrNull("title"),
                    source = obj.stringOrNull("source")
                )
            }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        /** 连接 10s，读 120s：模型逐字输出间隙可能较长，但必须有上限，避免悬挂连接。 */
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }
}
