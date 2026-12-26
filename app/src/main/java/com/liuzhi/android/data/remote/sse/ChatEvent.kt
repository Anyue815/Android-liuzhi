package com.liuzhi.android.data.remote.sse

import com.google.gson.annotations.SerializedName

/**
 * 问答流的事件模型，对应后端 routes/ai.js 的 sseSend：
 * data: {"type":"meta"|"delta"|"done"|"error", ...}
 *
 * 只有这四种事件，页面只需要按类型分发，不解析原始字符串。
 */
sealed class ChatEvent {
    /** 回答来源与引用，可能先到也可能后到（后端 answerFromDb 的 meta 在流末尾补发）。 */
    data class Meta(
        val source: String? = null,
        val route: String? = null,
        val refs: List<RefDto> = emptyList(),
        /** high / normal：药剂剂量类回答为 high，界面需加"照条目执行、不要加量"提示。 */
        val risk: String? = null,
        val imageUsed: Boolean = false
    ) : ChatEvent()

    /** 正文增量，逐段上屏。 */
    data class Delta(val text: String) : ChatEvent()

    /** 流正常结束。 */
    object Done : ChatEvent()

    /** 后端明确返回的错误（如"请输入问题"、内部错误），不是网络异常。 */
    data class Error(val message: String) : ChatEvent()
}

/** 引用来源，字段与后端 refs 一致。 */
data class RefDto(
    val table: String? = null,
    val title: String? = null,
    val source: String? = null
)

/** 历史消息：后端 generation.buildMessages 读的是 { role, text }，role 取 user / ai。 */
data class ChatMessageDto(
    @SerializedName("role") val role: String,
    @SerializedName("text") val text: String
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_AI = "ai"

        fun ofUser(text: String) = ChatMessageDto(ROLE_USER, text)
        fun ofAi(text: String) = ChatMessageDto(ROLE_AI, text)
    }
}

/** 随问题上传的照片，后端 extractImageView 读 base64 + mime。 */
data class ChatImageDto(
    @SerializedName("base64") val base64: String,
    @SerializedName("mime") val mime: String = "image/jpeg"
)

/** 请求体，字段名与后端 req.body 一致。 */
internal data class ChatRequestBody(
    @SerializedName("message") val message: String,
    @SerializedName("history") val history: List<ChatMessageDto>,
    @SerializedName("image") val image: ChatImageDto? = null
)
