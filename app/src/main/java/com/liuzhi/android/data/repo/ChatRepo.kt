package com.liuzhi.android.data.repo

import android.content.Context
import com.liuzhi.android.core.AppConfig
import com.liuzhi.android.core.net.ApiClient
import com.liuzhi.android.core.net.ApiException
import com.liuzhi.android.core.net.UnauthorizedException
import com.liuzhi.android.data.dto.ChatImageDto
import com.liuzhi.android.data.dto.ChatMetaDto
import com.liuzhi.android.data.dto.ChatTurnDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * AI 问答的 SSE 客户端：按行解析 `data:`，事件类型 delta / meta / done / error。
 * 取消（call.cancel）会抛 IOException，调用方按“用户停止”处理并保留已生成文本。
 */
class ChatRepo(private val context: Context) {

    private val client = ApiClient(context)
    private var activeCall: Call? = null

    fun cancel() {
        activeCall?.cancel()
    }

    suspend fun stream(
        message: String,
        history: List<ChatTurnDto>,
        image: ChatImageDto?,
        onDelta: (String) -> Unit,
        onMeta: (ChatMetaDto) -> Unit
    ) = withContext(Dispatchers.IO) {
        val payload = ChatRequestPayload(message, history.takeIf { it.isNotEmpty() }, image)
        val body = client.gson.toJson(payload).toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(AppConfig.baseUrl(context) + "api/ai/chat")
            .header("Accept", "text/event-stream")
            .post(body)
            .build()
        val call = client.okHttp.newCall(request)
        activeCall = call
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401) throw UnauthorizedException("登录已过期，请重新登录")
                    throw ApiException(response.code, "问答请求失败（HTTP ${response.code}）", response.code)
                }
                val source = response.body?.source() ?: throw ApiException(-1, "问答返回为空")
                ChatSseReader(client.gson, onDelta, onMeta).read(source)
            }
        } finally {
            activeCall = null
        }
    }
}

private data class ChatRequestPayload(
    val message: String,
    val history: List<ChatTurnDto>?,
    val image: ChatImageDto?
)